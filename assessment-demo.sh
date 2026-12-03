#!/usr/bin/env bash
set -euo pipefail
base="${1:-http://localhost:8000}"
requester="${REQUESTER_TOKEN:-ai-url-requester-demo}"
reviewer="${REVIEWER_TOKEN:-ai-url-reviewer-demo}"
headers=(-H "Authorization: Bearer $requester" -H 'content-type: application/json')
ids=()
for scenario in greenfield brownfield ambiguous; do
  body="{\"requirement\":\"Build a URL shortener with analytics, reliability, and governed delivery\",\"scenario\":\"$scenario\",\"risk_level\":\"medium\"}"
  response=$(curl -fsS -X POST "${headers[@]}" -d "$body" "$base/api/v1/workflows")
  ids+=("$(printf '%s' "$response" | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)")
done
for id in "${ids[@]}"; do
  curl -fsS "${headers[@]}" "$base/api/v1/workflows/$id/graph" >/dev/null
  curl -fsS "${headers[@]}" "$base/api/v1/workflows/$id/assessment" >/dev/null
done
curl -fsS -H "Authorization: Bearer $requester" -H 'content-type: application/json' -d '{"files":[{"path":"service.py","content":"def run():\n    return True"}]}' "$base/api/v1/assessment/artifact-quality" >/dev/null
echo "assessment scenarios submitted and evidence endpoints validated"

