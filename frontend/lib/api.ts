import { Link, Metrics, Workflow, WorkspaceData } from "./models";

export const api = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8000";
export type ApiResult<T = undefined> = {
  success: boolean;
  value?: T;
  message: string;
};

function authHeaders(token: string): HeadersInit {
  return { Authorization: `Bearer ${token}` };
}

export async function loadWorkspace(token: string): Promise<WorkspaceData> {
  const headers = authHeaders(token);
  const [linksResponse, workflowsResponse, metricsResponse] = await Promise.all(
    [
      fetch(`${api}/api/v1/links`, { headers }),
      fetch(`${api}/api/v1/workflows`, { headers }),
      fetch(`${api}/api/v1/workflows/summary/metrics`, { headers }),
    ],
  );
  const links: Link[] = linksResponse.ok ? await linksResponse.json() : [];
  const workflowResult = workflowsResponse.ok
    ? await workflowsResponse.json()
    : { items: [] };
  const metrics: Metrics = metricsResponse.ok
    ? await metricsResponse.json()
    : {};
  return { links, workflows: workflowResult.items ?? [], metrics };
}

export async function createLink(
  token: string,
  targetUrl: string,
  alias?: string,
): Promise<ApiResult> {
  const response = await fetch(`${api}/api/v1/links`, {
    method: "POST",
    headers: {
      ...authHeaders(token),
      "content-type": "application/json",
      "Idempotency-Key": crypto.randomUUID(),
    },
    body: JSON.stringify({
      target_url: targetUrl,
      custom_alias: alias || null,
    }),
  });
  if (response.ok)
    return { success: true, message: "Short link created successfully." };
  return {
    success: false,
    message: await errorMessage(response, "Link creation failed."),
  };
}

export async function createWorkflow(
  token: string,
  requirement: string,
  scenario: string,
): Promise<ApiResult<string>> {
  const response = await fetch(`${api}/api/v1/workflows`, {
    method: "POST",
    headers: { ...authHeaders(token), "content-type": "application/json" },
    body: JSON.stringify({
      requirement,
      scenario,
      risk_level: scenario === "ambiguous" ? "high" : "medium",
    }),
  });
  if (!response.ok)
    return {
      success: false,
      message: await errorMessage(response, "Workflow creation failed."),
    };
  const result = await response.json();
  return result.id
    ? {
        success: true,
        value: result.id,
        message: "Workflow created and queued for execution.",
      }
    : {
        success: false,
        message: "Workflow was created but did not return an id.",
      };
}

export async function deleteLink(
  token: string,
  linkId: string,
): Promise<boolean> {
  const response = await fetch(`${api}/api/v1/links/${linkId}`, {
    method: "DELETE",
    headers: authHeaders(token),
  });
  return response.ok;
}

async function errorMessage(
  response: Response,
  fallback: string,
): Promise<string> {
  try {
    const error = await response.json();
    return error.detail ?? `${fallback} (${response.status})`;
  } catch {
    return `${fallback} (${response.status})`;
  }
}
