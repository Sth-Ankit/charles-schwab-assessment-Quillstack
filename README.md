# Quillstack

[Read the Engineering Summary](ENGINEERING-SUMMARY.md)

Quillstack is a URL shortener and an engineering-workflow control plane. It includes link management, click analytics, approval gates, task dependencies, audit history, artifact checks, and greenfield, brownfield, and ambiguous scenarios.

The design follows SOLID boundaries: controllers handle HTTP, services hold business rules, repositories handle persistence, and agent providers implement a replaceable interface. PostgreSQL stores durable state; Redis provides shared rate limiting. Approval requests return immediately and a leased worker continues execution asynchronously. Ollama is the default provider with deterministic fallback.

## Run

```bash
cp .env.example .env
docker compose up --build
```

Frontend: `http://localhost:3000`  
API: `http://localhost:8000`  
Readiness: `http://localhost:8000/health/ready`

The home page is an operations console with separate URL Shortener, Workflow Orchestration, and Governance sections. It creates authenticated short links, opens redirects at `http://localhost:8000/{alias}`, and allows requester users to soft-delete links. Deleted aliases are excluded from inventory and return `404 NOT_FOUND` when resolved. The workflow page provides the dependency graph and reviewer approval controls.

For the local demo, keep `DEMO_MODE=true`. For an existing PostgreSQL volume, keep its original `POSTGRES_PASSWORD`.

## Authentication

```bash
curl http://localhost:8000/api/v1/auth/profiles
```

Use the returned token as `Authorization: Bearer <token>`. Requester credentials create workflows; reviewer credentials approve and roll back high-impact work.

API smoke test: `curl -H 'Authorization: Bearer ai-url-requester-demo' -H 'content-type: application/json' -H 'Idempotency-Key: demo-1' -d '{"target_url":"https://example.com/docs","custom_alias":"docs"}' http://localhost:8000/api/v1/links`

## Verify

```bash
docker compose build api worker
./assessment-demo.sh http://localhost:8000
```

The assessment harness submits all three scenarios and validates graph, evidence, brownfield, and artifact-quality endpoints.

## Layout

```text
backend/src/main/java/com/quillstack/
├── agent          Agent providers
├── assessment    Artifact validation
├── exception      API exceptions
├── model         Link models
├── repository    Persistence access
├── service       Link, auth, and workflow services
├── web           Controllers, filters, and errors
└── workflow      Workflow models and graph utilities
```
