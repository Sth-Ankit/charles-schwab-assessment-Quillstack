package com.quillstack.web;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private final StringRedisTemplate redis;
    private final boolean enabled;
    private final int limit;
    private final Duration window;

    public RateLimitFilter(StringRedisTemplate redis, @Value("${quillstack.rate-limit-enabled:true}") boolean enabled, @Value("${quillstack.rate-limit-requests:120}") int limit, @Value("${quillstack.rate-limit-window-seconds:60}") long seconds) {
        this.redis = redis;
        this.enabled = enabled;
        this.limit = Math.max(1, limit);
        this.window = Duration.ofSeconds(Math.max(1, seconds));
    }

    protected boolean shouldNotFilter(HttpServletRequest r) {
        return !enabled || r.getRequestURI().startsWith("/health/");
    }

    protected void doFilterInternal(HttpServletRequest r, HttpServletResponse s, FilterChain c) throws ServletException, IOException {
        try {
            String key = "quillstack:rate:" + r.getRemoteAddr() + ":" + r.getRequestURI();
            Long n = redis.opsForValue().increment(key);
            if (n != null && n == 1) redis.expire(key, window);
            if (n != null && n > limit) {
                s.setStatus(429);
                s.setContentType(MediaType.APPLICATION_JSON_VALUE);
                s.setHeader("Retry-After", String.valueOf(window.toSeconds()));
                s.getWriter().write("{\"title\":\"RATE_LIMITED\",\"status\":429,\"code\":\"RATE_LIMITED\",\"retryable\":true}");
                return;
            }
        } catch (RuntimeException e) {
            log.warn("Rate limit backend unavailable", e);
        }
        c.doFilter(r, s);
    }
}
