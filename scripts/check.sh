#!/usr/bin/env bash
set -euo pipefail

echo "=== Milestone 1 & 2 Repository Verification Gate ==="

REQUIRED_FILES=(
  "README.md"
  "docs/milestone-1/01-vision-and-scope.md"
  "docs/milestone-1/02-initial-domain-model.md"
  "docs/milestone-1/03-backlog-and-acceptance.md"
  "docs/milestone-1/04-wireframes-and-plan.md"
  "docs/milestone-1/05-team-agreements-and-dod.md"
  "docs/milestone-2/01-smells-and-solid-model.md"
  "docs/milestone-2/02-interfaces-and-dip.md"
  "docs/milestone-2/03-tdd-and-test-doubles.md"
  "docs/milestone-2/04-sprint-1-retrospective.md"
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

# Milestone 1 checks
check_heading "docs/milestone-1/01-vision-and-scope.md" "Vision Statement"
check_heading "docs/milestone-1/02-initial-domain-model.md" "classDiagram"
check_heading "docs/milestone-1/03-backlog-and-acceptance.md" "AQ-01"
check_heading "docs/milestone-1/04-wireframes-and-plan.md" "Capacity-Aware Sprint 1"
check_heading "docs/milestone-1/05-team-agreements-and-dod.md" "Definition of Done"

# Milestone 2 checks
check_heading "docs/milestone-2/01-smells-and-solid-model.md" "Change-Pressure"
check_heading "docs/milestone-2/01-smells-and-solid-model.md" "After UML Class Diagram"
check_heading "docs/milestone-2/01-smells-and-solid-model.md" "Liskov Substitution Principle"

check_heading "docs/milestone-2/02-interfaces-and-dip.md" "Client-Owned Narrow Interfaces"
check_heading "docs/milestone-2/02-interfaces-and-dip.md" "Notification Partial-Failure Policy"
check_heading "docs/milestone-2/02-interfaces-and-dip.md" "Composition Root"

check_heading "docs/milestone-2/03-tdd-and-test-doubles.md" "Red-Green-Refactor"
check_heading "docs/milestone-2/03-tdd-and-test-doubles.md" "TC-01"
check_heading "docs/milestone-2/03-tdd-and-test-doubles.md" "TC-12"
check_heading "docs/milestone-2/03-tdd-and-test-doubles.md" "Test Doubles Specification Table"

check_heading "docs/milestone-2/04-sprint-1-retrospective.md" "Actual Hours Spent"
check_heading "docs/milestone-2/04-sprint-1-retrospective.md" "Pull Request Peer Review Records"
check_heading "docs/milestone-2/04-sprint-1-retrospective.md" "Sprint 1 Retrospective"

echo "OK: All required Milestone 1 & 2 Markdown headings verified."

if command -v javac >/dev/null 2>&1 && command -v java >/dev/null 2>&1; then
  echo "=== Compiling and Running Java 17 SOLID & AAA Checks ==="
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

echo "=== ALL MILESTONE 1 & 2 CHECKS PASSED ==="
