export type Role = "requester" | "reviewer";

export type Link = {
  id: string;
  alias: string;
  target_url: string;
  click_count: number;
  status: string;
};

export type Workflow = {
  id: string;
  status: string;
  scenario: string;
  requirement: string;
  risk_level?: string;
};

export type Metrics = {
  total_runs?: number;
  completed?: number;
  success_rate?: number;
  retry_count?: number;
  rollback_count?: number;
  avg_latency_ms?: number;
  mttr_ms?: number;
};

export type WorkspaceData = {
  links: Link[];
  workflows: Workflow[];
  metrics: Metrics;
};
