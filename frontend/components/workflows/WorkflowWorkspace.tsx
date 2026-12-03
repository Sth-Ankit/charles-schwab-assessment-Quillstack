"use client";

import { FormEvent, useState } from "react";
import { createWorkflow } from "../../lib/api";
import { Workflow } from "../../lib/models";

type WorkflowWorkspaceProps = {
  token: string;
  workflows: Workflow[];
  onRefresh: () => void;
  onMessage: (message: string) => void;
};

export function WorkflowWorkspace({
  token,
  workflows,
  onRefresh,
  onMessage,
}: WorkflowWorkspaceProps) {
  const [requirement, setRequirement] = useState("");
  const [scenario, setScenario] = useState("greenfield");

  async function submit(event: FormEvent) {
    event.preventDefault();
    onMessage("Starting governed workflow…");
    const result = await createWorkflow(token, requirement, scenario);
    onMessage(result.message);
    if (result.success && result.value) {
      setRequirement("");
      onRefresh();
      window.location.href = `/workflows/${result.value}`;
    }
  }

  return (
    <section className="page-section">
      <div className="page-title">
        <div>
          <p className="section-kicker">SDLC ORCHESTRATION</p>
          <h2>Engineering workflows</h2>
          <p className="muted">
            Explicit dependencies, asynchronous agents, approvals, and evidence.
          </p>
        </div>
        <span className="section-badge">Governed execution</span>
      </div>
      <div className="two-column">
        <form className="surface create-form" onSubmit={submit}>
          <div className="form-heading">
            <div className="form-icon purple">⌘</div>
            <div>
              <h3>Start a workflow</h3>
              <p className="muted">
                Select a scenario to demonstrate requirement reasoning.
              </p>
            </div>
          </div>
          <label>
            Scenario
            <select
              value={scenario}
              onChange={(event) => setScenario(event.target.value)}
            >
              <option value="greenfield">Greenfield · new capability</option>
              <option value="brownfield">Brownfield · existing codebase</option>
              <option value="ambiguous">
                Ambiguous · clarification required
              </option>
            </select>
          </label>
          <label>
            Requirement
            <textarea
              required
              minLength={10}
              value={requirement}
              onChange={(event) => setRequirement(event.target.value)}
              placeholder="Describe the engineering outcome, constraints, or change request"
            />
          </label>
          <button className="primary-button" type="submit">
            Start governed workflow
          </button>
          <p className="form-footnote">
            Agent provider: Ollama, with deterministic fallback.
          </p>
        </form>
        <WorkflowInventory workflows={workflows} />
      </div>
    </section>
  );
}

function WorkflowInventory({ workflows }: { workflows: Workflow[] }) {
  return (
    <div className="surface table-card">
      <div className="card-heading">
        <div>
          <h3>Delivery activity</h3>
          <p className="muted">Runs, gates, and current state.</p>
        </div>
        <span className="table-count">{workflows.length} runs</span>
      </div>
      {workflows.length === 0 ? (
        <div className="empty-state">
          <strong>No workflows yet</strong>
          <span>Submit a requirement to begin orchestration.</span>
        </div>
      ) : (
        <div className="data-list">
          {workflows.map((workflow) => (
            <div className="data-row" key={workflow.id}>
              <div className="workflow-symbol">⌘</div>
              <div className="row-main">
                <a href={`/workflows/${workflow.id}`}>
                  <strong>{workflow.scenario}</strong>
                </a>
                <span>{workflow.requirement}</span>
              </div>
              <span className={`run-status ${workflow.status}`}>
                {workflow.status.replaceAll("_", " ")}
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
