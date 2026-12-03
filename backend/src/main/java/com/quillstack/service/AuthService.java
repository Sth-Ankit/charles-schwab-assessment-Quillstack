package com.quillstack.service;

import com.quillstack.exception.AppException;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class AuthService {
    @Value("${quillstack.requester-token}") String requester;
    @Value("${quillstack.reviewer-token}") String reviewer;
    @Value("${quillstack.demo-mode:false}") String demoMode;

    @PostConstruct
    void validate() {
        if (!Boolean.parseBoolean(demoMode) && (requester.isBlank() || reviewer.isBlank())) {
            throw new IllegalStateException("Access tokens must be configured when demo mode is disabled");
        }
    }

    public String actor(HttpServletRequest request) {
        String token = bearer(request);
        if (Objects.equals(token, requesterToken())) return "local-requester";
        if (Objects.equals(token, reviewerToken())) return "local-reviewer";
        throw new AppException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "A valid bearer token is required");
    }

    public String role(HttpServletRequest request) {
        return actor(request).endsWith("reviewer") ? "reviewer" : "requester";
    }

    public void require(HttpServletRequest request, String requiredRole) {
        if (!requiredRole.equals(role(request))) {
            throw new AppException(HttpStatus.FORBIDDEN, "FORBIDDEN", "The " + requiredRole + " role is required");
        }
    }

    public Map<String, Object> profiles() {
        if (!Boolean.parseBoolean(Optional.ofNullable(System.getenv("DEMO_MODE")).orElse(demoMode))) {
            throw new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Local demo profiles are disabled");
        }
        return Map.of("profiles", List.of(
                Map.of("role", "requester", "label", "Operator access", "token", requesterToken(), "description", "Create links and workflows."),
                Map.of("role", "reviewer", "label", "Approver access", "token", reviewerToken(), "description", "Approve checkpoints and roll back governed work.")
        ));
    }

    private String requesterToken() { return environmentToken("REQUESTER_TOKEN", requester); }

    private String reviewerToken() { return environmentToken("REVIEWER_TOKEN", reviewer); }

    private String environmentToken(String key, String fallback) {
        return Optional.ofNullable(System.getenv(key)).filter(value -> !value.isBlank()).orElse(fallback);
    }

    private String bearer(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) return "";
        String value = header.substring(7).trim();
        return value.isEmpty() || value.contains(",") || value.matches(".*\\s+.*") ? "" : value;
    }
}
