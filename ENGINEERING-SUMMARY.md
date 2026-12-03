# Engineering Summary

## Purpose

Quillstack is a URL-shortener and governed software-engineering control plane. It demonstrates two related
outcomes:

1. A usable short-link service with authenticated link creation, alias resolution, lifecycle management,
   privacy-conscious click recording, and deletion semantics.
2. An agentic SDLC system that turns a requirement into a reviewable, auditable engineering result under bounded
   autonomy.

The implementation is intentionally modular. HTTP concerns, business rules, persistence, agent providers, validation,
orchestration, and presentation are separate responsibilities.

## End-to-end behavior

### URL shortener

Requester access can create a link through `POST /api/v1/links`. The request supports a generated or custom alias, a
destination URL, an optional title, expiry, and redirect status. `Idempotency-Key` prevents duplicate writes when
clients retry a request.

The service validates the destination before persistence. Only HTTP and HTTPS are accepted. User-info credentials,
localhost, local domains, loopback, link-local, site-local, and other unsafe destinations are rejected. Aliases are
validated and protected by database uniqueness constraints.

Resolution is available at `/{alias}` and `/r/{alias}`. Only active, non-expired links redirect. A deleted or invalid
alias returns `404 NOT_FOUND`; an expired link returns `410 GONE`. Deletion is a soft delete so the lifecycle transition
and audit history remain recoverable, while the alias is no longer usable.

The UI exposes link creation, inventory, resolution, and deletion. Requester and reviewer roles are explicit; reviewers
can inspect but cannot create or delete links.

### Agentic engineering workflow

A requester submits a requirement and selects one of three scenarios:

- Greenfield: designs a new URL-shortener capability.
- Brownfield: inspects the mounted workspace and identifies impacted modules, APIs, tests, and configuration.
- Ambiguous: creates a clarification checkpoint before decomposition.

The workflow is persisted as a dependency graph. Core stages are intake, normalize, decompose, architecture, risk,
design approval, implementation, tests, security, documentation, release, and final approval. Brownfield and ambiguous
scenarios add their scenario-specific stages.

The worker claims pending runs with a lease and claim token. It executes dependency-ready stages asynchronously, records
each attempt, stores the generated artifact, and advances the graph. Architecture and risk are independent branches that
synchronize at design approval. Tests and security follow implementation. Approval responses return immediately; the
worker resumes after a reviewer decision.

The workflow dashboard shows the current run state, progress, active stage, every completed stage, attempt count,
provider, risk, approval queue, and the actual stage outcome. It polls for updates and clearly identifies when reviewer
credentials are required.

## AI integration

`AgentProvider` is the dependency-inversion boundary for model execution. It has two implementations:

- `OllamaAgentProvider` is the default provider and calls Ollama's `/api/generate` endpoint using the configured model
  and timeout.
- `DeterministicAgentProvider` is the controlled fallback used when Ollama is unavailable, times out, or returns an
  unsuccessful response.

Prompts are not embedded in controllers or workflow code. `PromptCatalog` defines a separate contract for each
engineering stage, including the agent role, objective, required evidence fields, and expected output. The prompts cover
requirements intake, normalization, decomposition, architecture, risk, brownfield analysis, implementation, testing,
security, documentation, and release readiness.

The model contract requires exactly one strict JSON object: no Markdown, code fences, headings, bullets, or text before
or after the object. The Ollama adapter removes accidental fences, extracts the JSON object when possible, stores the
full raw response, and stores a parsed structured response. Invalid JSON is recorded as invalid evidence rather than
silently treated as a successful engineering result.

The deterministic provider produces substantive URL-shortener evidence for every non-approval stage. Architecture output
includes components, API contracts, data flow, reliability controls, trade-offs, and failure modes. Risk output includes
severity and mitigations. Security output covers SSRF, identity, secrets, artifact isolation, and abuse controls. Test
output includes positive, negative, integration, concurrency, and failure cases. Release output includes evidence
requirements, blockers, rollback steps, and a recommendation.

## Data and database design

PostgreSQL is the system of record. Flyway migrations create and evolve the schema. The main tables are:

- `short_links`: alias, destination, lifecycle status, redirect type, expiry, click count, version, and timestamps.
- `click_events`: link reference, time, hashed visitor data, referrer domain, user-agent classification, and request
  identifier.
- `link_idempotency`: request key, request hash, and created link reference.
- `workflow_runs`: scenario, requirement, revision, generation, risk, provider, requester, status, lease, and
  timestamps.
- `workflow_tasks`: graph node, type, state, dependency identity, attempt count, maximum attempts, output, and error
  code.
- `task_dependencies`: explicit predecessor/successor edges.
- `approvals`: pending and completed human decisions, payload hash, reviewer, comment, and decision time.
- `artifacts`: generated content, version, hash, metadata, and validation state.
- `task_attempts`: provider, attempt number, duration, output, and failure details.
- `workflow_checkpoints`: recoverable workflow snapshots at approval and control boundaries.
- `workflow_decisions`: requirement and approval lineage with rationale and actor.
- `policy_evaluations`: security, compliance, and change-control outcomes.
- `audit_events`: actor, action, resource, outcome, detail, correlation ID, and timestamp.

Optimistic versioning protects link updates. Idempotency protects repeated creation requests. Transactional service
methods protect state changes. Leases and claim tokens prevent duplicate worker ownership. The schema intentionally
favors durable relational evidence over an opaque event stream for this prototype.

Redis provides shared rate limiting across API instances. It is not the source of truth for links or workflows.

## Security and change control

The local assessment uses explicit requester and reviewer bearer tokens. The requester can create and manage links and
submit workflows. The reviewer can approve, reject, and roll back governed work. High-impact design and final-release
steps cannot proceed without reviewer approval.

Security controls include:

- strict bearer-token parsing and role enforcement;
- correlation IDs on every request and error response;
- URL validation against SSRF and unsafe network destinations;
- idempotency and optimistic concurrency controls;
- hashed visitor and user-agent values rather than raw identity data;
- Redis-backed rate limiting;
- non-root API and worker containers;
- no Docker socket mounted into the worker;
- bounded Ollama timeouts and deterministic fallback;
- artifact path, size, placeholder, and unresolved-marker validation;
- safe-stop after exhausted retries or rejected approvals.

The approval, rollback, retry, checkpoint, policy, and audit records provide change-control evidence instead of relying
on application logs alone.

## Maintainability and design principles

The backend follows SOLID boundaries:

- Controllers translate HTTP requests and enforce access policy.
- Services own business rules and workflow transitions.
- Repositories isolate workflow persistence queries.
- `AgentProvider` applies dependency inversion to model execution.
- `PromptCatalog` isolates prompt policy from transport and orchestration.
- `ArtifactValidator` owns output quality rules.
- Value records define request and decision contracts.
- The DAG and state-machine utilities are independently testable.

The frontend follows the same separation. `app/page.tsx` composes the application; layout, dashboard, link, workflow,
and governance components own their own presentation and interactions. `lib/api.ts` owns HTTP calls, while
`lib/models.ts` owns shared types and `lib/roles.ts` owns access configuration.

The design avoids hidden cross-component state, duplicated API calls, controller-level SQL for workflow actions, and
model-specific assumptions in business logic. The main trade-off is that the prototype still uses JDBC maps for flexible
evidence records; a larger production system would introduce typed persistence models or a dedicated query layer.

## Validation and operational evidence

The Docker build runs Maven tests and packages the backend. The frontend runs a production Next.js build with TypeScript
checking. The assessment harness covers authentication, greenfield, brownfield, ambiguous scenarios, graph inspection,
evidence endpoints, and artifact quality.

Reliability metrics expose total runs, completed runs, success rate, retry count, rollback count, average end-to-end
latency, and approval recovery time. Detailed attempts, artifacts, checkpoints, decisions, policy evaluations, and audit
events remain available through authenticated endpoints.
