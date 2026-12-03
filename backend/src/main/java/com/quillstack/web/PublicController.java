package com.quillstack.web;

import com.quillstack.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class PublicController {
    private final JdbcTemplate db;

    public PublicController(JdbcTemplate db) { this.db = db; }

    @GetMapping("/health/live")
    Map<String, String> live() { return Map.of("status", "ok"); }

    @GetMapping("/health/ready")
    ResponseEntity<Map<String, String>> ready() {
        try {
            db.queryForObject("select 1", Integer.class);
            return ResponseEntity.ok(Map.of("status", "ready", "database", "ok"));
        } catch (Exception ignored) {
            return ResponseEntity.status(503).body(Map.of("status", "not_ready", "database", "unavailable"));
        }
    }

    @GetMapping("/api/v1/auth/me")
    Map<String, String> me(HttpServletRequest request, AuthService auth) {
        return Map.of("actor", auth.actor(request), "role", auth.role(request));
    }

    @GetMapping("/api/v1/auth/profiles")
    Map<String, Object> profiles(AuthService auth) { return auth.profiles(); }
}
