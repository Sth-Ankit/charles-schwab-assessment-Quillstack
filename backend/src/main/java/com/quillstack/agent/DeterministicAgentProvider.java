package com.quillstack.agent;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Primary
@Component
public class DeterministicAgentProvider implements AgentProvider {
    @Override
    public String name() { return "deterministic"; }

    @Override
    public AgentResult execute(String stage, String requirement, Map<String, Object> context) {
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("stage", stage);
        output.put("requirement", requirement);
        output.put("evidence_basis", "Deterministic URL-shortener engineering baseline");
        output.put("context_keys", context.keySet());

        switch (stage) {
            case "intake" -> intake(output);
            case "normalize" -> normalize(output, requirement);
            case "decompose" -> decompose(output);
            case "architecture" -> architecture(output);
            case "risk" -> risk(output);
            case "codebase_analysis" -> codebaseAnalysis(output);
            case "implementation" -> implementation(output);
            case "tests" -> tests(output);
            case "security" -> security(output);
            case "documentation" -> documentation(output);
            case "release" -> release(output);
            default -> output.put("result", "Stage is governed by a human approval gate.");
        }
        return new AgentResult(name(), output);
    }

    private void intake(Map<String, Object> output) {
        output.put("goal", "Provide a reliable URL-shortening service and a reviewable engineering workflow.");
        output.put("actors", List.of("requester creates and manages links", "reviewer approves high-impact workflow gates", "worker executes leased tasks"));
        output.put("in_scope", List.of("create short links", "resolve aliases", "record click events", "workflow evidence", "approval and rollback"));
        output.put("out_of_scope", List.of("custom domains", "user self-registration", "cross-region replication"));
        output.put("acceptance_criteria", List.of("duplicate writes are idempotent", "unsafe destinations are rejected", "deleted aliases do not redirect", "workflow outcomes are auditable"));
    }

    private void normalize(Map<String, Object> output, String requirement) {
        output.put("problem_statement", "Turn the requested change into a safe, testable URL-shortener capability without allowing redirects to unsafe destinations.");
        output.put("interpreted_requirement", requirement);
        output.put("assumptions", List.of("aliases are globally unique", "HTTP and HTTPS are supported", "click telemetry is aggregated without storing raw IP addresses"));
        output.put("ambiguities", List.of("retention period for click events", "custom alias ownership policy", "target availability checks at create time"));
        output.put("acceptance_criteria", List.of("target URL scheme is HTTP or HTTPS", "localhost/private/link-local destinations are blocked", "link lifecycle supports active, expired, and deleted states", "updates use optimistic version checks"));
    }

    private void decompose(Map<String, Object> output) {
        output.put("tasks", List.of(
                task("API contract", "Define create, list, update, delete, and redirect behavior", "request validation and response examples"),
                task("Persistence", "Store aliases, destinations, lifecycle state, versions, and idempotency keys", "migration and uniqueness checks"),
                task("Redirect path", "Resolve active aliases and record privacy-preserving click events", "active-only redirect integration test"),
                task("Workflow graph", "Persist ordered stages, dependencies, approvals, attempts, and artifacts", "acyclic graph and state transition tests"),
                task("Governance", "Require reviewer approval for design and release gates", "approval, rejection, rollback, and safe-stop evidence"),
                task("Validation", "Run unit, integration, security, artifact, and release-readiness checks", "all required evidence is present")
        ));
        output.put("dependencies", List.of("API contract -> persistence", "persistence -> redirect path", "architecture and risk -> design approval", "implementation -> tests and security", "all evidence -> release"));
        output.put("parallel_work", List.of("architecture and risk after decomposition", "tests and security after implementation"));
        output.put("exit_criteria", "Every task has a result, an attempt record, and a linked artifact or explicit safe-stop reason.");
    }

    private void architecture(Map<String, Object> output) {
        output.put("components", List.of(
                component("Link API", "Spring controller and LinkService", "create/list/update/delete with bearer authorization"),
                component("Redirect handler", "Alias lookup and redirect response", "active-state and expiry validation before Location header"),
                component("Workflow API", "WorkflowController and WorkflowService", "create, detail, graph, approval, retry, rollback, and evidence endpoints"),
                component("Worker", "leased scheduled executor", "claims pending runs, executes ready tasks, records attempts and artifacts"),
                component("Agent provider", "OllamaAgentProvider with deterministic fallback", "stage-specific evidence generation behind AgentProvider"),
                component("Persistence", "PostgreSQL with Flyway migrations", "durable workflow, link, approval, and audit state"),
                component("Rate limiting", "Redis-backed filter", "shared per-client and per-path request limits")
        ));
        output.put("api_contracts", List.of("POST /api/v1/links with Idempotency-Key", "GET /{alias} and GET /r/{alias} for redirects", "DELETE /api/v1/links/{id} soft-deletes a link", "POST /api/v1/workflows creates a governed run", "POST /api/v1/workflows/{id}/approvals/{approvalId}/decision resumes or safe-stops execution"));
        output.put("data_flow", List.of("request -> correlation and rate-limit filters -> controller -> service -> PostgreSQL", "redirect -> alias lookup -> lifecycle check -> privacy-preserving click event -> Location response", "worker -> claim lease -> dependency-ready task -> agent provider -> task attempt/artifact/audit"));
        output.put("reliability", List.of("transactional writes", "optimistic link versioning", "idempotency keys", "worker leases and claim tokens", "bounded retries", "deterministic provider fallback", "safe-stop on exhausted attempts"));
        output.put("trade_offs", List.of("PostgreSQL is authoritative and simpler than a distributed event log", "scheduled polling is easier to operate for the prototype than a broker", "soft delete preserves auditability but keeps aliases reserved"));
        output.put("failure_modes", List.of("Ollama timeout -> deterministic provider", "worker crash -> lease expiry and reclaim", "approval rejection -> safe-stop", "database unavailable -> readiness failure and no false success"));
    }

    private void risk(Map<String, Object> output) {
        output.put("risks", List.of(
                risk("SSRF through destination URL", "high", "Reject localhost, local domains, loopback, link-local, site-local, and non-HTTP schemes; add security tests."),
                risk("Duplicate alias or repeated POST", "medium", "Database uniqueness plus Idempotency-Key request hash comparison."),
                risk("Agent produces unsafe or incomplete artifacts", "high", "Validate paths, size, placeholders, and unresolved markers before release readiness."),
                risk("Worker crash or duplicate execution", "high", "Use transactional claim token and lease expiry; persist task attempts."),
                risk("Unreviewed high-impact change", "high", "Pause at design and final approval gates; require reviewer role."),
                risk("Click telemetry exposes personal data", "medium", "Hash visitor and user-agent values; store referrer domain only.")));
        output.put("validation_plan", List.of("API contract tests", "private-network URL rejection tests", "concurrent alias tests", "worker lease recovery test", "approval rejection and rollback test", "artifact-quality test"));
        output.put("rollback_plan", "Reviewer invokes rollback with a reason; the run revision increments, pending tasks are reset, and the audit event records the decision lineage.");
    }

    private void codebaseAnalysis(Map<String, Object> output) {
        output.put("impacted_modules", List.of("com.quillstack.web.LinkController", "com.quillstack.service.LinkService", "db/migration/V1__initial.sql", "frontend/components/links", "workflow service and agent provider boundaries"));
        output.put("current_behavior", List.of("links use optimistic versions", "redirects only allow ACTIVE links", "workflow execution is asynchronous through a leased worker", "reviewer decisions are persisted before work resumes"));
        output.put("data_flow", "LinkController -> AuthService -> LinkService -> JdbcTemplate -> short_links/click_events; WorkflowController -> WorkflowService -> workflow tables -> worker/provider.");
        output.put("compatibility_risks", List.of("migration changes must preserve existing aliases", "status transitions must not bypass approval gates", "frontend API clients must preserve bearer headers"));
        output.put("recommended_checks", List.of("run Maven tests", "run frontend production build", "run authenticated smoke test", "submit all three scenarios", "verify graph, assessment, and evidence endpoints"));
    }

    private void implementation(Map<String, Object> output) {
        output.put("files_to_change", List.of("link controller/service/model", "workflow service/provider", "Flyway migration", "API tests", "README and OpenAPI"));
        output.put("implementation_plan", List.of("validate destination and alias", "persist link atomically with idempotency record", "resolve only active links", "record task attempts and artifacts", "gate high-impact work with reviewer approval"));
        output.put("invariants", List.of("alias is unique", "deleted links never redirect", "approval decisions are single-use", "worker cannot hold two leases for one run", "release readiness requires completed tasks and passing artifact quality"));
        output.put("migration_notes", "Use additive Flyway migrations for new columns and indexes; never rewrite existing link identifiers or aliases.");
    }

    private void tests(Map<String, Object> output) {
        output.put("test_layers", List.of("unit tests for validation and state machines", "repository integration tests against PostgreSQL", "API tests for authorization and contracts", "worker tests for leases and retries", "end-to-end smoke test for all scenarios"));
        output.put("test_cases", List.of("valid HTTPS URL creates a link", "private and local destinations are rejected", "same Idempotency-Key returns the original link", "deleted alias returns 404", "approval pauses execution", "approval resumes execution", "rejection safe-stops the run", "Ollama failure uses deterministic fallback"));
        output.put("negative_cases", List.of("missing bearer token", "wrong role", "stale link version", "duplicate alias", "expired link", "cycle in workflow graph", "artifact with unsafe path"));
        output.put("coverage_gaps", List.of("load testing at redirect peak", "multi-node worker contention", "real Ollama quality evaluation"));
    }

    private void security(Map<String, Object> output) {
        output.put("security_findings", List.of("redirect destinations are an SSRF boundary", "demo bearer tokens are not production identity", "generated artifacts require isolation before executing code", "rate limiting must fail closed for protected production paths"));
        output.put("controls", List.of("role-based requester/reviewer authorization", "strict bearer parsing", "URL scheme and IP-range validation", "hashed visitor identifiers", "non-root containers", "worker without Docker socket", "bounded model timeout", "artifact path and content validation"));
        output.put("residual_risks", List.of("replace demo tokens with OIDC", "add TLS and external secret management", "run generated code in a sandbox", "add centralized security monitoring"));
        output.put("verification_commands", List.of("curl without bearer expects 401", "requester approval expects 403", "localhost target expects 422", "deleted alias expects 404", "artifact-quality endpoint rejects traversal paths"));
    }

    private void documentation(Map<String, Object> output) {
        output.put("documents", List.of("README setup and credentials", "OpenAPI contract", "engineering summary", "production readiness limitations"));
        output.put("setup", List.of("copy .env.example to .env", "docker compose up --build -d", "open localhost:3000", "select Requester or Reviewer access"));
        output.put("operations", List.of("inspect api/worker logs", "check /health/ready", "review workflow attempts and audit", "retry only safe-stopped runs"));
        output.put("troubleshooting", List.of("401 means bearer token does not match runtime configuration", "404 for deleted alias is expected", "WAITING_APPROVAL requires reviewer token", "Ollama unavailable is safe when deterministic fallback is enabled"));
    }

    private void release(Map<String, Object> output) {
        output.put("release_checklist", List.of("Maven tests pass", "frontend production build passes", "database migrations apply", "health readiness is green", "authentication smoke test passes", "all three assessment scenarios produce evidence", "approval and rollback paths are verified"));
        output.put("evidence", List.of("task attempts", "artifacts and hashes", "checkpoints", "policy evaluations", "workflow decisions", "audit events", "reliability metrics"));
        output.put("blockers", List.of("production identity, TLS, secrets, backups, centralized observability, load testing, and sandboxing remain deployment prerequisites"));
        output.put("recommendation", "Assessment-ready for local governed execution; require production platform controls before external deployment.");
    }

    private Map<String, Object> task(String name, String objective, String exitCriteria) {
        return Map.of("name", name, "objective", objective, "exit_criteria", exitCriteria);
    }

    private Map<String, Object> component(String name, String responsibility, String contract) {
        return Map.of("name", name, "responsibility", responsibility, "contract", contract);
    }

    private Map<String, Object> risk(String name, String severity, String mitigation) {
        return Map.of("risk", name, "severity", severity, "mitigation", mitigation);
    }
}
