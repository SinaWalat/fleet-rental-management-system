#!/usr/bin/env bash
set -euo pipefail

echo "=== Milestone 1 Repository Verification Gate ==="

REQUIRED_FILES=(
  "README.md"
  "docs/milestone-1/01-vision-and-scope.md"
  "docs/milestone-1/02-initial-domain-model.md"
  "docs/milestone-1/03-backlog-and-acceptance.md"
  "docs/milestone-1/04-wireframes-and-plan.md"
  "docs/milestone-1/05-team-agreements-and-dod.md"
)

for file in "${REQUIRED_FILES[@]}"; do
  if [[ ! -f "$file" ]]; then
    echo "FAIL: Missing required file: $file"
    exit 1
  fi
  echo "OK: Found $file"
done

check_heading() {
  local file="$1"
  local pattern="$2"
  if ! grep -q "$pattern" "$file"; then
    echo "FAIL: Missing required section/content '$pattern' in $file"
    exit 1
  fi
}

check_heading "docs/milestone-1/01-vision-and-scope.md" "Vision Statement"
check_heading "docs/milestone-1/01-vision-and-scope.md" "Scope Boundary Table"
check_heading "docs/milestone-1/01-vision-and-scope.md" "Decision Notes"

check_heading "docs/milestone-1/02-initial-domain-model.md" "Encapsulation Diagnosis"
check_heading "docs/milestone-1/02-initial-domain-model.md" "classDiagram"
check_heading "docs/milestone-1/02-initial-domain-model.md" "Scenario Responsibility Walkthrough"

check_heading "docs/milestone-1/03-backlog-and-acceptance.md" "Ordered Product Backlog"
check_heading "docs/milestone-1/03-backlog-and-acceptance.md" "Story Card"
check_heading "docs/milestone-1/03-backlog-and-acceptance.md" "AQ-01"
check_heading "docs/milestone-1/03-backlog-and-acceptance.md" "AQ-05"

check_heading "docs/milestone-1/04-wireframes-and-plan.md" "View A"
check_heading "docs/milestone-1/04-wireframes-and-plan.md" "View B"
check_heading "docs/milestone-1/04-wireframes-and-plan.md" "View C"
check_heading "docs/milestone-1/04-wireframes-and-plan.md" "Capacity-Aware Sprint 1"

check_heading "docs/milestone-1/05-team-agreements-and-dod.md" "Definition of Done"
check_heading "docs/milestone-1/05-team-agreements-and-dod.md" "Kanban"
check_heading "docs/milestone-1/05-team-agreements-and-dod.md" "Pull Request"

echo "OK: All required Milestone 1 Markdown headings verified."

if command -v javac >/dev/null 2>&1 && command -v java >/dev/null 2>&1; then
  echo "=== Compiling and Running Java 17 Starter Checks ==="
  OUT_DIR="$(mktemp -d)"
  trap 'rm -rf "$OUT_DIR"' EXIT
  javac --release 17 -d "$OUT_DIR" \
    src/main/java/com/fleetrental/*.java \
    src/test/java/com/fleetrental/*.java
  java -cp "$OUT_DIR" com.fleetrental.FleetRentalChecks
else
  if [[ "${CI:-}" == "true" ]]; then
    echo "FAIL: Java 17 compiler (javac) not found in CI environment."
    exit 1
  fi
  echo "WARN: javac not found locally; skipping Java checks (will run in GitHub Actions CI)."
fi

echo "=== ALL MILESTONE 1 CHECKS PASSED ==="
