import { Metrics, Link, Workflow } from "../../lib/models";
import { MetricCard } from "./MetricCard";

type OverviewProps = {
  links: Link[];
  workflows: Workflow[];
  metrics: Metrics;
  api: string;
  onNavigate: (value: string) => void;
};

export function Overview({
  links,
  workflows,
  metrics,
  api,
  onNavigate,
}: OverviewProps) {
  const totalClicks = links.reduce(
    (sum, link) => sum + (link.click_count ?? 0),
    0,
  );
  const pendingApprovals = workflows.filter(
    (workflow) => workflow.status === "WAITING_APPROVAL",
  ).length;
  return (
    <>
      <section className="welcome-row">
        <div>
          <p className="eyebrow">CONTROLLED AUTONOMY</p>
          <h2>Operations overview</h2>
          <p className="muted">
            A concise view of service activity, delivery health, and governance
            signals.
          </p>
        </div>
        <a
          className="health-link"
          href={`${api}/health/ready`}
          target="_blank"
          rel="noreferrer"
        >
          <span className="status-dot" /> API operational
        </a>
      </section>
      <section className="metrics-grid">
        <MetricCard
          label="Short links"
          value={String(links.length)}
          detail={`${totalClicks} total clicks`}
        />
        <MetricCard
          label="Workflow runs"
          value={String(metrics.total_runs ?? workflows.length)}
          detail={`${metrics.completed ?? 0} completed`}
        />
        <MetricCard
          label="Success rate"
          value={
            metrics.success_rate == null
              ? "—"
              : `${Math.round(metrics.success_rate * 100)}%`
          }
          detail={`${metrics.retry_count ?? 0} retries`}
          tone="green"
        />
        <MetricCard
          label="Approval queue"
          value={String(pendingApprovals)}
          detail="Reviewer action required"
          tone={pendingApprovals ? "amber" : "green"}
        />
      </section>
      <section className="overview-grid">
        <div className="surface overview-card">
          <div className="card-heading">
            <div>
              <h3>Start with a workspace</h3>
              <p className="muted">Choose the task you need to perform.</p>
            </div>
          </div>
          <button className="launch-card" onClick={() => onNavigate("links")}>
            <span className="launch-icon">↗</span>
            <span>
              <strong>URL Shortener</strong>
              <small>Create links and inspect click analytics.</small>
            </span>
            <b>›</b>
          </button>
          <button
            className="launch-card"
            onClick={() => onNavigate("workflows")}
          >
            <span className="launch-icon purple">⌘</span>
            <span>
              <strong>Engineering workflows</strong>
              <small>Run scenarios through governed orchestration.</small>
            </span>
            <b>›</b>
          </button>
        </div>
        <div className="surface overview-card">
          <div className="card-heading">
            <div>
              <h3>System controls</h3>
              <p className="muted">What is protected in this environment.</p>
            </div>
          </div>
          <div className="control-list">
            <Control
              label="Human approval gates"
              detail="Design and release actions pause for review."
            />
            <Control
              label="Bounded agent execution"
              detail="Leases, retries, fallback, and safe-stop."
            />
            <Control
              label="Evidence retention"
              detail="Artifacts, decisions, checkpoints, and audit trail."
            />
          </div>
          <button
            className="text-button"
            onClick={() => onNavigate("evidence")}
          >
            Review governance evidence
          </button>
        </div>
      </section>
    </>
  );
}

function Control({ label, detail }: { label: string; detail: string }) {
  return (
    <div>
      <span className="control-check">✓</span>
      <span>
        <strong>{label}</strong>
        <small>{detail}</small>
      </span>
    </div>
  );
}
