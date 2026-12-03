package com.quillstack.agent;

import java.util.Map;

/** Defines the engineering contract for every agent stage. */
public final class PromptCatalog {
    private static final Map<String, StagePrompt> PROMPTS = Map.ofEntries(
            entry("intake", "Requirements analyst", "Extract the user goal, actors, constraints, non-goals, and acceptance signals.", "goal, actors, constraints, non_goals, acceptance_criteria"),
            entry("normalize", "Product and systems analyst", "Normalize the request into a precise engineering problem. Identify ambiguity and make explicit assumptions.", "problem_statement, assumptions, ambiguities, acceptance_criteria"),
            entry("decompose", "Technical delivery planner", "Break the problem into independently verifiable tasks with dependencies, owners, risks, and exit criteria.", "tasks, dependencies, sequencing, exit_criteria"),
            entry("architecture", "Staff software architect", "Design a maintainable URL shortener architecture covering APIs, data flow, persistence, security, scalability, and failure handling.", "components, api_contracts, data_flow, trade_offs, failure_modes"),
            entry("risk", "Principal reliability and security engineer", "Review the proposed change for security, privacy, reliability, compliance, operational, and rollback risks.", "risks, severity, mitigations, validation_plan, rollback_plan"),
            entry("codebase_analysis", "Senior brownfield engineer", "Inspect the existing workspace and identify impacted modules, interfaces, data flows, tests, configuration, and compatibility risks.", "impacted_files, current_behavior, proposed_changes, regression_risks"),
            entry("implementation", "Senior implementation engineer", "Translate the approved design into production-quality modular code. Preserve boundaries, validation, observability, and safe change control.", "files_to_change, implementation_plan, invariants, migration_notes"),
            entry("tests", "Test and quality engineer", "Create a layered validation plan covering unit, integration, API contract, security, concurrency, failure, and acceptance tests.", "test_cases, fixtures, negative_cases, coverage_gaps"),
            entry("security", "Application security engineer", "Validate authentication, authorization, SSRF protection, input validation, secret handling, isolation, and abuse controls.", "security_findings, controls, residual_risks, verification_commands"),
            entry("documentation", "Developer experience engineer", "Produce concise operational and developer documentation for setup, API usage, workflows, approvals, failure handling, and troubleshooting.", "documents, setup, api_usage, operations, troubleshooting"),
            entry("release", "Release and change-control engineer", "Assess release readiness using the prior evidence. Verify tests, migration safety, observability, rollback, approvals, and known limitations.", "release_checklist, evidence, blockers, rollback_steps, recommendation")
    );

    private PromptCatalog() { }

    public static String prompt(String stage, String requirement, Map<String, Object> context) {
        StagePrompt definition = PROMPTS.getOrDefault(stage, new StagePrompt("Engineering agent", "Complete the assigned engineering stage with defensible evidence.", "summary, evidence, risks, next_steps"));
        return "You are the " + definition.role() + " in a governed software delivery workflow.\n"
                + "Stage: " + stage + "\n"
                + "Requirement: " + requirement + "\n"
                + "Available context: " + context + "\n\n"
                + "Objective: " + definition.objective() + "\n"
                + "Return exactly one valid JSON object and nothing else. Do not use Markdown, code fences, headings, bullets, commentary, or text before or after the JSON. "
                + "Use only the requested JSON fields: " + definition.outputFields() + ". Use plain text values, arrays, and nested objects. Escape newlines inside strings. "
                + "Do not invent execution results. Clearly label assumptions and unknowns inside the JSON. Ensure the response can be parsed by a strict JSON parser.";
    }

    private static Map.Entry<String, StagePrompt> entry(String stage, String role, String objective, String outputFields) {
        return Map.entry(stage, new StagePrompt(role, objective, outputFields));
    }

    private record StagePrompt(String role, String objective, String outputFields) { }
}
