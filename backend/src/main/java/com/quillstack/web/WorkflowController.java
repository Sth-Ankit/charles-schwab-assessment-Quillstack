package com.quillstack.web;

import com.quillstack.assessment.ArtifactValidator;
import com.quillstack.repository.WorkflowRepository;
import com.quillstack.service.AuthService;
import com.quillstack.service.WorkflowService;
import com.quillstack.workflow.ApprovalDecision;
import com.quillstack.workflow.RequirementRevision;
import com.quillstack.workflow.RollbackRequest;
import com.quillstack.workflow.WorkflowCreate;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import com.quillstack.exception.AppException;
import java.util.*;

@RestController
@RequestMapping("/api/v1/workflows")
public class WorkflowController {
    private final WorkflowService workflows;
    private final AuthService auth;
    private final JdbcTemplate db;
    private final WorkflowRepository repository;
    private final ArtifactValidator validator;

    public WorkflowController(WorkflowService workflows, AuthService auth, JdbcTemplate db, WorkflowRepository repository, ArtifactValidator validator) {
        this.workflows = workflows;
        this.auth = auth;
        this.db = db;
        this.repository = repository;
        this.validator = validator;
    }

    @PostMapping
    Map<String, Object> create(@Valid @RequestBody WorkflowCreate request, HttpServletRequest http) {
        auth.require(http, "requester");
        return workflows.create(request, auth.actor(http));
    }

    @GetMapping
    List<Map<String, Object>> list(HttpServletRequest http) {
        auth.actor(http);
        return (List<Map<String, Object>>) workflows.list().get("items");
    }

    @GetMapping("/summary/metrics")
    Map<String, Object> metrics(HttpServletRequest http) { auth.actor(http); return workflows.metrics(); }

    @GetMapping("/{id}")
    Map<String, Object> get(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return workflows.detail(id); }

    @PostMapping("/{id}/approvals/{approvalId}/decision")
    Map<String, Object> decide(@PathVariable String id, @PathVariable String approvalId, @RequestBody ApprovalDecision decision, HttpServletRequest http) {
        auth.require(http, "reviewer");
        return workflows.decide(id, approvalId, decision, auth.actor(http));
    }

    @PostMapping("/{id}/cancel")
    Map<String, Object> cancel(@PathVariable String id, HttpServletRequest http) { auth.require(http, "requester"); workflows.cancel(id); return workflows.detail(id); }

    @PostMapping("/{id}/requirements")
    Map<String, Object> revise(@PathVariable String id, @RequestBody RequirementRevision revision, HttpServletRequest http) { auth.require(http, "requester"); workflows.revise(id, revision); return workflows.detail(id); }

    @GetMapping("/{id}/graph")
    Map<String, Object> graph(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return Map.of("nodes", repository.tasks(id), "edges", repository.edges(id)); }

    @GetMapping("/{id}/approvals")
    List<Map<String, Object>> approvals(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return db.queryForList("select id,action,risk_level,status,reviewer,comment,requested_at from approvals where run_id=? order by requested_at desc", id); }

    @PostMapping("/{id}/retry")
    Map<String, Object> retry(@PathVariable String id, HttpServletRequest http) { auth.require(http, "requester"); workflows.retry(id, auth.actor(http)); return workflows.detail(id); }

    @PostMapping("/{id}/rollback")
    Map<String, Object> rollback(@PathVariable String id, @RequestBody RollbackRequest request, HttpServletRequest http) {
        auth.require(http, "reviewer");
        if (request.reason() == null || request.reason().isBlank()) throw new AppException(HttpStatus.UNPROCESSABLE_ENTITY, "REQUEST_VALIDATION_ERROR", "Rollback reason is required");
        workflows.rollback(id, request.reason(), auth.actor(http));
        return workflows.detail(id);
    }

    @GetMapping("/{id}/artifacts")
    List<Map<String, Object>> artifacts(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return db.queryForList("select id,kind,version,content,sha256,status,metadata_json metadata,created_at from artifacts where run_id=? order by created_at", id); }

    @GetMapping("/{id}/attempts")
    List<Map<String, Object>> attempts(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return db.queryForList("select a.id,t.node_key task,a.attempt_number,a.revision,a.provider,a.status,a.duration_ms,a.error_code,a.created_at from task_attempts a join workflow_tasks t on t.id=a.task_id where t.run_id=? order by a.created_at desc", id); }

    @GetMapping("/{id}/checkpoints")
    List<Map<String, Object>> checkpoints(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return db.queryForList("select id,revision,reason,state,created_at from workflow_checkpoints where run_id=? order by created_at desc", id); }

    @GetMapping("/{id}/decisions")
    List<Map<String, Object>> decisions(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return db.queryForList("select id,task_id,revision,decision_type type,decision,rationale,actor,created_at from workflow_decisions where run_id=? order by created_at desc", id); }

    @GetMapping("/{id}/policies")
    List<Map<String, Object>> policies(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return db.queryForList("select id,task_id,revision,policy,outcome,detail,created_at from policy_evaluations where run_id=? order by created_at desc", id); }

    @GetMapping("/{id}/audit")
    List<Map<String, Object>> audit(@PathVariable String id, HttpServletRequest http) { auth.actor(http); return db.queryForList("select id,action,resource_type,resource_id,outcome,detail,correlation_id,created_at from audit_events where run_id=? order by created_at desc", id); }

    @GetMapping("/{id}/assessment")
    Map<String, Object> assessment(@PathVariable String id, HttpServletRequest http) {
        auth.actor(http);
        var rows = repository.findRun(id);
        if (rows.isEmpty()) throw new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Workflow not found");
        List<Map<String, Object>> files = new ArrayList<>();
        repository.activeArtifacts(id).forEach(a -> files.add(Map.of("path", String.valueOf(a.get("kind")), "content", String.valueOf(a.get("content")))));
        var quality = validator.validate(files);
        return Map.of("workflow_id", id, "status", String.valueOf(rows.get(0).get("status")), "scenario", rows.get(0).get("scenario"), "artifact_quality", Map.of("passed", quality.passed(), "score", quality.score(), "findings", quality.findings()), "release_ready", "COMPLETED".equals(rows.get(0).get("status")) && quality.passed());
    }
}
