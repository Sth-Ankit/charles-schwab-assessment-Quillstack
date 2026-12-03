CREATE INDEX IF NOT EXISTS ix_workflow_claims ON workflow_runs(status, claim_token);
CREATE INDEX IF NOT EXISTS ix_task_dependencies_successor ON task_dependencies(successor_id);
