"use client";

type NavigationProps = { active: string; onNavigate: (value: string) => void };

const primaryItems = [
  ["overview", "▦", "Overview"],
  ["links", "↗", "URL Shortener"],
  ["workflows", "⌘", "Workflows"],
];
const governanceItems = [
  ["evidence", "✓", "Evidence & Audit"],
  ["policies", "⊙", "Policies"],
];

function NavItem({
  item,
  active,
  onNavigate,
}: {
  item: string[];
  active: string;
  onNavigate: (value: string) => void;
}) {
  const [key, icon, label] = item;
  return (
    <button
      className={`nav-item ${active === key ? "active" : ""}`}
      onClick={() => onNavigate(key)}
    >
      <span>{icon}</span>
      {label}
    </button>
  );
}

export function Navigation({ active, onNavigate }: NavigationProps) {
  return (
    <aside className="sidebar">
      <div className="brand">
        <div className="brand-mark">Q</div>
        <div>
          <strong>Quillstack</strong>
          <span>Engineering platform</span>
        </div>
      </div>
      <div className="workspace-label">WORKSPACE</div>
      {primaryItems.map((item) => (
        <NavItem
          key={item[0]}
          item={item}
          active={active}
          onNavigate={onNavigate}
        />
      ))}
      <div className="workspace-label">GOVERNANCE</div>
      {governanceItems.map((item) => (
        <NavItem
          key={item[0]}
          item={item}
          active={active}
          onNavigate={onNavigate}
        />
      ))}
      <div className="sidebar-footer">
        <span className="status-dot" />
        <div>
          <strong>Local environment</strong>
          <span>Demo access enabled</span>
        </div>
      </div>
    </aside>
  );
}
