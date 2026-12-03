"use client";

import { Role } from "../../lib/models";
import { roles } from "../../lib/roles";

type HeaderProps = {
  role: Role;
  onRoleChange: (role: Role) => void;
  onRefresh: () => void;
  refreshing: boolean;
};

export function Header({
  role,
  onRoleChange,
  onRefresh,
  refreshing,
}: HeaderProps) {
  return (
    <header className="topbar">
      <div>
        <p className="breadcrumb">WORKSPACE / OPERATIONS</p>
        <h1>Engineering operations</h1>
      </div>
      <div className="topbar-actions">
        <span className="environment">
          <span className="status-dot" />
          Local
        </span>
        <label className="role-picker">
          <span>Acting as</span>
          <select
            value={role}
            onChange={(event) => onRoleChange(event.target.value as Role)}
          >
            {(Object.keys(roles) as Role[]).map((value) => (
              <option key={value} value={value}>
                {roles[value].label}
              </option>
            ))}
          </select>
        </label>
        <button
          className="icon-button"
          onClick={onRefresh}
          aria-label="Refresh data"
          disabled={refreshing}
        >
          {refreshing ? "…" : "↻"}
        </button>
      </div>
    </header>
  );
}
