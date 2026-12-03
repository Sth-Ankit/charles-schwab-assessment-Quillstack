import { Role } from "./models";

export const roles: Record<
  Role,
  {
    label: string;
    token: string;
    description: string;
  }
> = {
  requester: {
    label: "Requester",
    token: "ai-url-requester-demo",
    description: "Creates links and starts engineering workflows.",
  },
  reviewer: {
    label: "Reviewer",
    token: "ai-url-reviewer-demo",
    description: "Approves, rejects, and rolls back governed work.",
  },
};
