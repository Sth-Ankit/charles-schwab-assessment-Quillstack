#!/usr/bin/env bash
set -euo pipefail
base="${1:-http://localhost:8000}"
requester="${REQUESTER_TOKEN:-ai-url-requester-demo}"
reviewer="${REVIEWER_TOKEN:-ai-url-reviewer-demo}"
curl -fsS -H "Authorization: Bearer $requester" "$base/api/v1/auth/me"
curl -fsS -H "Authorization: Bearer $reviewer" "$base/api/v1/auth/me"
echo "authentication smoke test passed"

