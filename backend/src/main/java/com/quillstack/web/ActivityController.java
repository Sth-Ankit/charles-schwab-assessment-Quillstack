package com.quillstack.web;

import com.quillstack.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
public class ActivityController {
    private final JdbcTemplate db;
    private final AuthService auth;

    public ActivityController(JdbcTemplate db, AuthService auth) {
        this.db = db;
        this.auth = auth;
    }

    @GetMapping("/api/v1/activity")
    List<Map<String, Object>> activity(HttpServletRequest r) {
        auth.actor(r);
        return db.queryForList("select id,action,resource_type,resource_id,actor,outcome,detail,correlation_id,created_at from audit_events order by created_at desc limit 100");
    }
}
