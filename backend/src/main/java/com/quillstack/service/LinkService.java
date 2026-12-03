package com.quillstack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quillstack.QuillstackApplication;
import com.quillstack.exception.AppException;
import com.quillstack.model.LinkCreate;
import com.quillstack.model.LinkUpdate;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class LinkService {
    private static final List<Integer> REDIRECT_TYPES = List.of(301, 302, 307, 308);
    private static final String ACTIVE = "ACTIVE";
    private static final String DELETED = "DELETED";

    private final JdbcTemplate db;
    private final ObjectMapper json;

    public LinkService(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    public Map<String, Object> create(LinkCreate request, String idempotencyKey) {
        validateRequest(request);
        String alias = request.custom_alias() == null ? randomAlias() : request.custom_alias();
        String requestHash = QuillstackApplication.json(json, request);

        Map<String, Object> existing = findIdempotentRequest(idempotencyKey, requestHash);
        if (existing != null) return row(existing);

        try {
            String id = UUID.randomUUID().toString();
            db.update("insert into short_links(id,alias,target_url,title,status,redirect_type,expires_at,click_count,version) "
                            + "values(?,?,?,?,?,?,?,?,?)", id, alias, request.target_url(), request.title(), ACTIVE,
                    request.redirect_type() == null ? 302 : request.redirect_type(),
                    request.expires_at() == null ? null : request.expires_at().toLocalDateTime(), 0, 1);
            if (idempotencyKey != null) {
                db.update("insert into link_idempotency(key,request_hash,link_id) values(?,?,?)", idempotencyKey, requestHash, id);
            }
            return get(id);
        } catch (DataAccessException exception) {
            throw new AppException(HttpStatus.CONFLICT, "CONFLICT", "Alias or idempotency key is already in use");
        }
    }

    public List<Map<String, Object>> list(int limit, int offset) {
        return db.queryForList("select * from short_links where status <> ? order by created_at desc limit ? offset ?", DELETED, limit, offset)
                .stream().map(this::row).toList();
    }

    public Map<String, Object> get(String id) {
        List<Map<String, Object>> rows = db.queryForList("select * from short_links where id=? and status <> ?", id, DELETED);
        if (rows.isEmpty()) throw new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Link not found");
        return row(rows.get(0));
    }

    public Map<String, Object> update(String id, LinkUpdate request) {
        if (request.version() == null) {
            throw new AppException(HttpStatus.BAD_REQUEST, "REQUEST_VALIDATION_ERROR", "version is required");
        }
        int updated = db.update("update short_links set title=coalesce(?,title),status=coalesce(?,status),expires_at=coalesce(?,expires_at),"
                        + "version=version+1,updated_at=CURRENT_TIMESTAMP where id=? and version=? and status <> ?",
                request.title(), normalizeStatus(request.status()),
                request.expires_at() == null ? null : request.expires_at().toLocalDateTime(), id, request.version(), DELETED);
        if (updated != 1) throw new AppException(HttpStatus.CONFLICT, "CONFLICT", "Link was changed; refresh and retry");
        return get(id);
    }

    public void delete(String id) {
        get(id);
        db.update("update short_links set status=?,version=version+1,updated_at=CURRENT_TIMESTAMP where id=?", DELETED, id);
    }

    public Map<String, Object> resolve(String alias, HttpServletRequest request, HttpServletResponse response) {
        Map<String, Object> link = findByAlias(alias);
        validateResolvable(link);
        recordClick(link, request);
        int redirectType = ((Number) link.get("redirect_type")).intValue();
        response.setStatus(redirectType);
        response.setHeader("Location", String.valueOf(link.get("target_url")));
        return link;
    }

    public Map<String, Object> analytics(String id) {
        Map<String, Object> link = get(id);
        return Map.of("link_id", id,
                "total_clicks", ((Number) link.get("click_count")).intValue(),
                "daily", db.queryForList("select date(occurred_at) day,count(*) clicks from click_events "
                        + "where link_id=? group by date(occurred_at) order by day", id));
    }

    private void validateRequest(LinkCreate request) {
        validateUrl(request.target_url());
        validateAlias(request.custom_alias() == null ? randomAlias() : request.custom_alias());
        validateRedirect(request.redirect_type());
    }

    private Map<String, Object> findIdempotentRequest(String key, String requestHash) {
        if (key == null) return null;
        List<Map<String, Object>> rows = db.queryForList("select l.*,i.request_hash from link_idempotency i "
                + "join short_links l on l.id=i.link_id where i.key=?", key);
        if (rows.isEmpty()) return null;
        if (!Objects.equals(requestHash, String.valueOf(rows.get(0).get("request_hash")))) {
            throw new AppException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED", "Idempotency-Key was already used with a different request");
        }
        return rows.get(0);
    }

    private Map<String, Object> findByAlias(String alias) {
        List<Map<String, Object>> rows = db.queryForList("select * from short_links where lower(alias)=lower(?)", alias);
        if (rows.isEmpty()) throw new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Link not found");
        return rows.get(0);
    }

    private void validateResolvable(Map<String, Object> link) {
        if (!ACTIVE.equals(String.valueOf(link.get("status")))) {
            throw new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Link not found");
        }
        Object expiry = link.get("expires_at");
        if (expiry == null) return;
        try {
            OffsetDateTime expiresAt = OffsetDateTime.parse(expiry.toString().replace(' ', 'T') + "Z");
            if (expiresAt.isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
                throw new AppException(HttpStatus.GONE, "GONE", "This link has expired");
            }
        } catch (AppException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AppException(HttpStatus.GONE, "GONE", "This link has expired");
        }
    }

    private void recordClick(Map<String, Object> link, HttpServletRequest request) {
        String id = String.valueOf(link.get("id"));
        db.update("insert into click_events(id,link_id,visitor_hash,referrer_domain,user_agent_class,request_id) values(?,?,?,?,?,?)",
                UUID.randomUUID().toString(), id,
                QuillstackApplication.sha(Optional.ofNullable(request.getRemoteAddr()).orElse("")),
                host(request.getHeader("Referer")),
                QuillstackApplication.sha(Optional.ofNullable(request.getHeader("User-Agent")).orElse("unknown")).substring(0, 16),
                UUID.randomUUID().toString());
        db.update("update short_links set click_count=click_count+1 where id=?", id);
    }

    private Map<String, Object> row(Map<String, Object> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        source.forEach((key, value) -> result.put(key, "status".equalsIgnoreCase(key) && value != null
                ? String.valueOf(value).toLowerCase(Locale.ROOT) : value));
        return result;
    }

    private void validateUrl(String value) {
        try {
            URI uri = URI.create(value);
            if (!List.of("http", "https").contains(uri.getScheme()) || uri.getUserInfo() != null) throw new IllegalArgumentException();
            String host = uri.getHost();
            if (host == null || host.equalsIgnoreCase("localhost") || host.endsWith(".local")) throw new IllegalArgumentException();
            InetAddress address = InetAddress.getByName(host);
            if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress() || address.isSiteLocalAddress()) {
                throw new IllegalArgumentException();
            }
        } catch (Exception exception) {
            throw new AppException(HttpStatus.UNPROCESSABLE_ENTITY, "REQUEST_VALIDATION_ERROR", "Destination URL is unsafe or invalid");
        }
    }

    private void validateAlias(String value) {
        if (value.length() < 4 || value.length() > 64 || !value.matches("[A-Za-z0-9_-]+")) {
            throw new AppException(HttpStatus.UNPROCESSABLE_ENTITY, "REQUEST_VALIDATION_ERROR", "Alias may contain only letters, numbers, hyphens, and underscores");
        }
    }

    private void validateRedirect(Integer value) {
        if (value != null && !REDIRECT_TYPES.contains(value)) {
            throw new AppException(HttpStatus.UNPROCESSABLE_ENTITY, "REQUEST_VALIDATION_ERROR", "Redirect type must be 301, 302, 307, or 308");
        }
    }

    private String normalizeStatus(String value) { return value == null ? null : value.toUpperCase(Locale.ROOT); }

    private String randomAlias() {
        String characters = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder alias = new StringBuilder(8);
        for (int index = 0; index < 8; index++) alias.append(characters.charAt(ThreadLocalRandom.current().nextInt(characters.length())));
        return alias.toString();
    }

    private String host(String value) {
        try { return value == null ? null : URI.create(value).getHost(); }
        catch (Exception ignored) { return null; }
    }
}
