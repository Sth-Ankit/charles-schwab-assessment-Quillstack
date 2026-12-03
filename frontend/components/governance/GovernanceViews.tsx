import { Metrics, Workflow } from "../../lib/models";

type GovernanceProps = {
  api: string;
  workflows: Workflow[];
  metrics: Metrics;
  view: "evidence" | "policies";
};

const policies = [
  [
    "Change control",
    "High-impact design and release steps require a reviewer.",
    "Approval gate",
  ],
  [
    "Security",
    "URLs reject private, loopback, local, and unsafe destinations.",
    "Request validation",
  ],
  [
    "Agent safety",
    "Model calls are time-bounded and fall back deterministically.",
    "Provider policy",
  ],
  [
    "Execution safety",
    "Tasks use leases, bounded retries, claim tokens, and safe-stop.",
    "Worker state machine",
  ],
  [
    "Artifact quality",
    "Generated output is checked before release readiness.",
    "Validator",
  ],
];

export function GovernanceViews({
  api,
  workflows,
  metrics,
  view,
}: GovernanceProps) {
  if (view === "policies") return <Policies />;
  const latest = workflows[0];
  return (
    <section className="page-section">
      <div className="page-title">
        <div>
          <p className="section-kicker">GOVERNANCE</p>
          <h2>Evidence &amp; audit</h2>
          <p className="muted">
            Review the records that make autonomous execution accountable.
          </p>
        </div>
      </div>
      <div className="evidence-grid">
        <Evidence
          icon="✓"
          title="Artifact quality"
          text="Generated artifacts are checked for unsafe paths, oversized content, placeholders, and unresolved markers before release readiness."
          href={`${api}/api/v1/activity`}
          label="Open activity API"
        />
        <Evidence
          icon="⌁"
          title="Decision lineage"
          text="Requirements, revisions, provider output, approval decisions, checkpoints, and policy evaluations remain connected to each run."
          href={latest ? `/workflows/${latest.id}` : "#"}
          label="Open latest workflow"
          tone="purple"
        />
        <Evidence
          icon="◌"
          title="Reliability evidence"
          text={`Current reliability view: ${metrics.retry_count ?? 0} retries, ${metrics.rollback_count ?? 0} rollbacks, and ${Math.round(metrics.avg_latency_ms ?? 0)} ms average latency.`}
          href={`${api}/api/v1/workflows/summary/metrics`}
          label="Open metrics API"
          tone="amber"
        />
      </div>
    </section>
  );
}

function Evidence({
  icon,
  title,
  text,
  href,
  label,
  tone = "",
}: {
  icon: string;
  title: string;
  text: string;
  href: string;
  label: string;
  tone?: string;
}) {
  return (
    <div className="surface evidence-card">
      <span className={`evidence-icon ${tone}`}>{icon}</span>
      <h3>{title}</h3>
      <p>{text}</p>
      <a
        href={href}
        target={href.startsWith("http") ? "_blank" : undefined}
        rel={href.startsWith("http") ? "noreferrer" : undefined}
      >
        {label}
      </a>
    </div>
  );
}

function Policies() {
  return (
    <section className="page-section">
      <div className="page-title">
        <div>
          <p className="section-kicker">GOVERNANCE</p>
          <h2>Policies and autonomy boundaries</h2>
          <p className="muted">
            Controls applied before agents can produce reviewable engineering
            outcomes.
          </p>
        </div>
      </div>
      <div className="policy-table surface">
        <div className="policy-row policy-head">
          <span>Control</span>
          <span>Purpose</span>
          <span>Enforcement</span>
        </div>
        {policies.map((policy) => (
          <div className="policy-row" key={policy[0]}>
            <strong>{policy[0]}</strong>
            <span>{policy[1]}</span>
            <em>{policy[2]}</em>
          </div>
        ))}
      </div>
    </section>
  );
}
