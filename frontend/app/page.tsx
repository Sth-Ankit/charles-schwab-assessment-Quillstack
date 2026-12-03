"use client";

import { useCallback, useEffect, useState } from "react";
import { GovernanceViews } from "../components/governance/GovernanceViews";
import { Overview } from "../components/dashboard/Overview";
import { Header } from "../components/layout/Header";
import { Navigation } from "../components/layout/Navigation";
import { RoleNotice } from "../components/layout/RoleNotice";
import { LinkWorkspace } from "../components/links/LinkWorkspace";
import { WorkflowWorkspace } from "../components/workflows/WorkflowWorkspace";
import { loadWorkspace, api } from "../lib/api";
import { Link, Metrics, Role, Workflow } from "../lib/models";
import { roles } from "../lib/roles";

export default function Home() {
  const [active, setActive] = useState("overview");
  const [role, setRole] = useState<Role>("requester");
  const [links, setLinks] = useState<Link[]>([]);
  const [workflows, setWorkflows] = useState<Workflow[]>([]);
  const [metrics, setMetrics] = useState<Metrics>({});
  const [message, setMessage] = useState("");
  const [refreshing, setRefreshing] = useState(false);
  const token = roles[role].token;

  const refresh = useCallback(async () => {
    setRefreshing(true);
    try {
      const data = await loadWorkspace(token);
      setLinks(data.links);
      setWorkflows(data.workflows);
      setMetrics(data.metrics);
      setMessage("Data refreshed.");
    } finally {
      setRefreshing(false);
    }
  }, [token]);

  useEffect(() => {
    refresh();
  }, [refresh]);

  function navigate(view: string) {
    setMessage("");
    setActive(view);
  }

  return (
    <div className="app-shell">
      <Navigation active={active} onNavigate={navigate} />
      <div className="app-content">
        <Header
          role={role}
          onRoleChange={setRole}
          onRefresh={refresh}
          refreshing={refreshing}
        />
        <main className="content">
          <RoleNotice role={role} />
          {active === "overview" && (
            <Overview
              links={links}
              workflows={workflows}
              metrics={metrics}
              api={api}
              onNavigate={navigate}
            />
          )}
          {active === "links" && (
            <LinkWorkspace
              token={token}
              canManage={role === "requester"}
              links={links}
              onRefresh={refresh}
              onMessage={setMessage}
            />
          )}
          {active === "workflows" && (
            <WorkflowWorkspace
              token={token}
              workflows={workflows}
              onRefresh={refresh}
              onMessage={setMessage}
            />
          )}
          {(active === "evidence" || active === "policies") && (
            <GovernanceViews
              api={api}
              workflows={workflows}
              metrics={metrics}
              view={active}
            />
          )}
          <p className="toast" aria-live="polite">
            {message}
          </p>
        </main>
      </div>
    </div>
  );
}
