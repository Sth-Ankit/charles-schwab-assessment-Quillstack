package com.quillstack.web;

import com.quillstack.model.LinkCreate;
import com.quillstack.model.LinkUpdate;
import com.quillstack.service.AuthService;
import com.quillstack.service.LinkService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/links")
public class LinkController {
    private final LinkService links;
    private final AuthService auth;

    public LinkController(LinkService links, AuthService auth) {
        this.links = links;
        this.auth = auth;
    }

    @PostMapping
    Map<String, Object> create(@Valid @RequestBody LinkCreate request,
                                @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                HttpServletRequest http) {
        auth.require(http, "requester");
        return links.create(request, idempotencyKey);
    }

    @GetMapping
    List<Map<String, Object>> list(@RequestParam(defaultValue = "50") int limit,
                                    @RequestParam(defaultValue = "0") int offset,
                                    HttpServletRequest http) {
        auth.actor(http);
        return links.list(Math.min(limit, 100), offset);
    }

    @GetMapping("/{id}")
    Map<String, Object> get(@PathVariable String id, HttpServletRequest http) {
        auth.actor(http);
        return links.get(id);
    }

    @PatchMapping("/{id}")
    Map<String, Object> update(@PathVariable String id, @RequestBody LinkUpdate request, HttpServletRequest http) {
        auth.require(http, "requester");
        return links.update(id, request);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable String id, HttpServletRequest http) {
        auth.require(http, "requester");
        links.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/analytics")
    Map<String, Object> analytics(@PathVariable String id, HttpServletRequest http) {
        auth.actor(http);
        return links.analytics(id);
    }
}
