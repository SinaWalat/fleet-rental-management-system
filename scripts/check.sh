#!/usr/bin/env bash
set -euo pipefail

echo "=== Milestone 1, 2 & 3 Repository Verification Gate ==="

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
  "docs/milestone-3/01-adapter-and-creational-patterns.md"
  "docs/milestone-3/02-strategy-and-state-models.md"
  "docs/milestone-3/03-layered-package-architecture.md"
  "docs/milestone-3/04-sprint-2-retrospective.md"
  "docs/ADR-001-layered-architecture.md"
)

for file in "${REQUIRED_FILES[@]}"; do
  if [[ ! -s "$file" ]]; then
    echo "FAIL: Missing or empty required file: $file"
    exit 1
  fi
  echo "OK: Found $file"
done

echo "=== Checking 4-Layer Package Permitted-Dependency Matrix ==="

if grep -rnE "import[[:space:]]+com\.fleetrental\.(ui|application|infrastructure)(\.|;)" src/main/java/com/fleetrental/domain/; then
  echo "FAIL: Forbidden outward import detected in com.fleetrental.domain!"
  exit 1
fi
echo "OK: domain has zero outward package dependencies."

if grep -rnE "import[[:space:]]+com\.fleetrental\.(ui|infrastructure)(\.|;)" src/main/java/com/fleetrental/application/; then
  echo "FAIL: Forbidden import detected in com.fleetrental.application!"
  exit 1
fi
echo "OK: application imports only from domain."

if grep -rnE "import[[:space:]]+com\.fleetrental\.(ui|application)(\.|;)" src/main/java/com/fleetrental/infrastructure/; then
  echo "FAIL: Forbidden import detected in com.fleetrental.infrastructure!"
  exit 1
fi
echo "OK: infrastructure depends only on domain ports (DIP)."

if grep -rnE --exclude="FleetRentalCompositionRoot.java" "import[[:space:]]+com\.fleetrental\.infrastructure(\.|;)" src/main/java/com/fleetrental/ui/; then
  echo "FAIL: UI presentation class imports infrastructure directly!"
  exit 1
fi
echo "OK: Only FleetRentalCompositionRoot in ui wires infrastructure."

if grep -nE "public[[:space:]]+.*setStatus[[:space:]]*\(" src/main/java/com/fleetrental/domain/RentalLifecycle.java; then
  echo "FAIL: Unrestricted public setStatus(...) found on RentalLifecycle!"
  exit 1
fi
echo "OK: RentalLifecycle exposes no unrestricted public setStatus setter."

echo "=== Compiling and Running All 19 Java 17 AAA Checks (TC-01..TC-19) ==="
OUT_DIR=$(mktemp -d)
trap 'rm -rf "$OUT_DIR"' EXIT

javac -d "$OUT_DIR" $(find src/main/java src/test/java -name "*.java")
java -cp "$OUT_DIR" com.fleetrental.FleetRentalChecks
java -cp "$OUT_DIR" com.fleetrental.PatternChecks

echo "=== ALL MILESTONE 1, 2 & 3 VERIFICATION CHECKS PASSED ==="
