import { Role } from "../../lib/models";
import { roles } from "../../lib/roles";

export function RoleNotice({ role }: { role: Role }) {
  const access = roles[role];
  return (
    <div className="role-notice">
      <span className="role-icon">{role === "requester" ? "R" : "✓"}</span>
      <div>
        <strong>{access.label} access</strong>
        <span>{access.description}</span>
      </div>
      <code>{access.token}</code>
    </div>
  );
}
