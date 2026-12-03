"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { api } from "../../../lib/api";
import { Role } from "../../../lib/models";
import { roles } from "../../../lib/roles";

type Task = {
  id: string;
  key: string;
  type: string;
  status: string;
  risk_level: string;
  attempt_count: number;
  max_attempts: number;
  error_code?: string;
  output?: string;
};
type Approval = {
  id: string;
  action: string;
  status: string;
  risk_level: string;
  reviewer?: string;
  comment?: string;
};
type WorkflowDetail = {
  id: string;
  status: string;
  scenario: string;
  requirement: string;
  risk_level: string;
  provider: string;
  created_at: string;
  tasks: Task[];
};

export default function WorkflowPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const [id, setId] = useState("");
  const [role, setRole] = useState<Role>("requester");
  const [data, setData] = useState<WorkflowDetail | null>(null);
  const [approvals, setApprovals] = useState<Approval[]>([]);
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);
  const [lastRefreshed, setLastRefreshed] = useState<Date | null>(null);
  const token = roles[role].token;

  const load = useCallback(
    async (workflowId: string, showLoading = false) => {
      if (showLoading) setLoading(true);
      const headers = { Authorization: `Bearer ${token}` };
      const [workflowResponse, approvalsResponse] = await Promise.all([
        fetch(`${api}/api/v1/workflows/${workflowId}`, { headers }),
        fetch(`${api}/api/v1/workflows/${workflowId}/approvals`, { headers }),
      ]);
      if (workflowResponse.ok) setData(await workflowResponse.json());
      if (approvalsResponse.ok) setApprovals(await approvalsResponse.json());
      setLastRefreshed(new Date());
      setLoading(false);
    },
    [token],
  );

  useEffect(() => {
    params.then((result) => setId(result.id));
  }, [params]);

  useEffect(() => {
    if (!id) return;
    load(id, true);
    const interval = window.setInterval(() => load(id), 3000);
    return () => window.clearInterval(interval);
  }, [id, load]);

  async function decide(approvalId: string, decision: "approved" | "rejected") {
    setMessage("Saving reviewer decision…");
    const response = await fetch(
      `${api}/api/v1/workflows/${id}/approvals/${approvalId}/decision`,
      {
        method: "POST",
        headers: {
          Authorization: `Bearer ${token}`,
          "content-type": "application/json",
        },
        body: JSON.stringify({
          decision,
          comment: `${decision} from review console`,
        }),
      },
    );
    setMessage(
      response.ok
        ? `Decision ${decision}. The worker will continue automatically.`
        : "Decision failed. Reviewer access is required.",
    );
    if (response.ok) load(id, true);
  }

  const currentTask = useMemo(
    () =>
      data?.tasks.find(
        (task) =>
          !["completed", "failed", "cancelled"].includes(
            task.status.toLowerCase(),
          ),
      ),
    [data],
  );
  const pendingApprovals = approvals.filter(
    (approval) => approval.status.toLowerCase() === "pending",
  );
  const completed =
    data?.tasks.filter((task) => task.status.toLowerCase() === "completed")
      .length ?? 0;
  const total = data?.tasks.length ?? 0;
  const progress = total ? Math.round((completed / total) * 100) : 0;

  if (!data)
    return (
      <main className="workflow-page">
        <a href="/">← Back to operations</a>
        <div className="workflow-loading">
          <div className="loading-spinner" />
          <p>Loading workflow state…</p>
        </div>
      </main>
    );
  return (
    <main className="workflow-page">
      <div className="workflow-toolbar">
        <a href="/">← Back to operations</a>
        <div className="workflow-actions">
          <span className="live-indicator">
            <span className="status-dot" /> Live updates every 3s
          </span>
          <button
            className="refresh-button"
            onClick={() => load(id, true)}
            disabled={loading}
          >
            {loading ? "Refreshing…" : "Refresh now"}
          </button>
        </div>
      </div>
      <section className="workflow-hero">
        <div>
          <p className="eyebrow">WORKFLOW / {id.slice(0, 8).toUpperCase()}</p>
          <h1>{data.scenario} engineering workflow</h1>
          <p className="workflow-requirement">{data.requirement}</p>
          <div className="workflow-meta">
            <span>
              Risk: <strong>{data.risk_level}</strong>
            </span>
            <span>
              Provider: <strong>{data.provider}</strong>
            </span>
            <span>
              Updated:{" "}
              <strong>{lastRefreshed?.toLocaleTimeString() ?? "—"}</strong>
            </span>
          </div>
        </div>
        <span className={`large-status ${data.status}`}>
          {data.status.replaceAll("_", " ")}
        </span>
      </section>
      <section className="workflow-summary">
        <div className="progress-card">
          <div className="summary-heading">
            <span>Execution progress</span>
            <strong>
              {completed} of {total} stages
            </strong>
          </div>
          <div className="progress-track">
            <span style={{ width: `${progress}%` }} />
          </div>
          <p>
            {progress === 100
              ? "All stages completed."
              : currentTask?.key
                ? `Current stage: ${formatStage(currentTask.key)}`
                : "Waiting for the worker to claim this run."}
          </p>
        </div>
        <div
          className={`attention-card ${pendingApprovals.length ? "needs-review" : ""}`}
        >
          <span className="attention-icon">
            {pendingApprovals.length ? "!" : "✓"}
          </span>
          <div>
            <strong>
              {pendingApprovals.length
                ? "Reviewer action required"
                : "No action required"}
            </strong>
            <p>
              {pendingApprovals.length
                ? "Switch to Reviewer access below to approve or reject the pending gate."
                : "The worker is executing within the configured autonomy boundary."}
            </p>
          </div>
        </div>
      </section>
      <section className="workflow-layout">
        <div className="surface stages-card">
          <div className="card-heading">
            <div>
              <h2>Execution stages</h2>
              <p className="muted">
                The worker advances only when dependencies and gates allow it.
              </p>
            </div>
          </div>
          <div className="stage-list">
            {data.tasks.map((task, index) => (
              <StageRow
                key={task.id}
                task={task}
                index={index}
                active={currentTask?.id === task.id}
              />
            ))}
          </div>
        </div>
        <aside className="workflow-side">
          <div className="surface access-card">
            <h2>Review access</h2>
            <p className="muted">Choose the identity used for this workflow.</p>
            <label>
              Acting as
              <select
                value={role}
                onChange={(event) => setRole(event.target.value as Role)}
              >
                <option value="requester">Requester · view progress</option>
                <option value="reviewer">Reviewer · approve gates</option>
              </select>
            </label>
            <div className="access-description">
              <strong>{roles[role].label}</strong>
              <span>{roles[role].description}</span>
              <code>{roles[role].token}</code>
            </div>
          </div>
          <div className="surface approvals-card">
            <div className="card-heading">
              <div>
                <h2>Decision gates</h2>
                <p className="muted">Approval requests pause execution.</p>
              </div>
              <span className="table-count">
                {pendingApprovals.length} pending
              </span>
            </div>
            {approvals.length === 0 ? (
              <p className="muted">No approval request has been created yet.</p>
            ) : (
              approvals.map((approval) => (
                <div className="approval-row" key={approval.id}>
                  <div>
                    <strong>{formatStage(approval.action)}</strong>
                    <span className={`approval-status ${approval.status}`}>
                      {approval.status}
                    </span>
                  </div>
                  {approval.status.toLowerCase() === "pending" && (
                    <div className="approval-actions">
                      {role === "reviewer" ? (
                        <>
                          <button
                            onClick={() => decide(approval.id, "approved")}
                          >
                            Approve
                          </button>
                          <button
                            className="reject-button"
                            onClick={() => decide(approval.id, "rejected")}
                          >
                            Reject
                          </button>
                        </>
                      ) : (
                        <span className="reviewer-required">
                          Reviewer token required
                        </span>
                      )}
                    </div>
                  )}
                </div>
              ))
            )}
          </div>
        </aside>
      </section>
      <p className="workflow-message" aria-live="polite">
        {message}
      </p>
    </main>
  );
}

function StageRow({
  task,
  index,
  active,
}: {
  task: Task;
  index: number;
  active: boolean;
}) {
  const status = task.status.toLowerCase();
  const completed = status === "completed";
  const failed = status === "failed";
  return (
    <div className={`stage-row ${active ? "active" : ""}`}>
      <div
        className={`stage-marker ${completed ? "completed" : ""} ${failed ? "failed" : ""}`}
      >
        {completed ? "✓" : failed ? "!" : index + 1}
      </div>
      <div className="stage-content">
        <div className="stage-title">
          <strong>{formatStage(task.key)}</strong>
          <span className={`stage-status ${status}`}>{status}</span>
        </div>
        <span className="stage-type">
          {task.type} stage · attempt {task.attempt_count}/{task.max_attempts}
        </span>
        {task.error_code && (
          <span className="stage-error">{task.error_code}</span>
        )}
        {completed && task.output && (
          <details className="stage-outcome">
            <summary>View stage outcome</summary>
            <pre>{formatOutcome(task.output)}</pre>
          </details>
        )}
      </div>
      {active && <span className="stage-now">Current</span>}
    </div>
  );
}

function formatStage(value: string) {
  return value
    .replaceAll("_", " ")
    .replace(/\b\w/g, (character) => character.toUpperCase());
}

function formatOutcome(output: string) {
  try {
    return JSON.stringify(JSON.parse(output), null, 2);
  } catch {
    return output;
  }
}
