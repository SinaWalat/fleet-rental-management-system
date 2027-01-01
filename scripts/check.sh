#!/usr/bin/env bash
set -euo pipefail

OUT_DIR=$(mktemp -d)
trap 'rm -rf "$OUT_DIR"' EXIT

echo "======================================================================"
echo "STAGE 1: Compile, Documentation & 4-Layer Architecture Dependency Gate"
echo "======================================================================"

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
  "docs/milestone-4/01-legacy-characterisation-and-seam.md"
  "docs/milestone-4/02-flow-metrics-and-change-impact.md"
  "docs/milestone-4/03-boundary-tests-flag-and-cicd.md"
  "docs/milestone-4/04-sprint-3-retrospective.md"
  "docs/ADR-002-injected-change-and-flag.md"
)

for file in "${REQUIRED_FILES[@]}"; do
  if [[ ! -s "$file" ]]; then
    echo "FAIL: Missing or empty required file: $file"
    exit 1
  fi
done
echo "OK: All ${#REQUIRED_FILES[@]} Milestone 1-4 documents & ADRs verified."

if grep -rnE "import[[:space:]]+com\.fleetrental\.(ui|application|infrastructure)(\.|;)" src/main/java/com/fleetrental/domain/; then
  echo "FAIL: Forbidden outward import detected in com.fleetrental.domain!"
  exit 1
fi
if grep -rnE "import[[:space:]]+com\.fleetrental\.(ui|infrastructure)(\.|;)" src/main/java/com/fleetrental/application/; then
  echo "FAIL: Forbidden import detected in com.fleetrental.application!"
  exit 1
fi
if grep -rnE "import[[:space:]]+com\.fleetrental\.(ui|application)(\.|;)" src/main/java/com/fleetrental/infrastructure/; then
  echo "FAIL: Forbidden import detected in com.fleetrental.infrastructure!"
  exit 1
fi
if grep -rnE --exclude="FleetRentalCompositionRoot.java" "import[[:space:]]+com\.fleetrental\.infrastructure(\.|;)" src/main/java/com/fleetrental/ui/; then
  echo "FAIL: UI presentation class imports infrastructure directly!"
  exit 1
fi
if grep -nE "public[[:space:]]+.*setStatus[[:space:]]*\(" src/main/java/com/fleetrental/domain/RentalLifecycle.java; then
  echo "FAIL: Unrestricted public setStatus(...) found on RentalLifecycle!"
  exit 1
fi
echo "OK: 4x4 Permitted-Dependency Matrix and State invariants verified."

mkdir -p "$OUT_DIR/main-classes" "$OUT_DIR/test-classes" "$OUT_DIR/dist"
javac -d "$OUT_DIR/main-classes" $(find src/main/java -name "*.java")
javac -cp "$OUT_DIR/main-classes" -d "$OUT_DIR/test-classes" $(find src/test/java -name "*.java")
CP="$OUT_DIR/main-classes:$OUT_DIR/test-classes"
echo "OK: Clean Java 17 compilation of main & test sources."

echo "======================================================================"
echo "STAGE 2: Fast Unit, Pattern & Legacy Characterisation Suite (25 Checks)"
echo "======================================================================"
java -cp "$CP" com.fleetrental.FleetRentalChecks
java -cp "$CP" com.fleetrental.PatternChecks
java -cp "$CP" com.fleetrental.infrastructure.LegacyReportCharacterisationChecks

echo "======================================================================"
echo "STAGE 3: Real Boundary & Contract Integration Suite (8 Checks)"
echo "======================================================================"
java -cp "$CP" com.fleetrental.BoundaryContractChecks

echo "======================================================================"
echo "STAGE 4: End-to-End CR-01 Feature Flag OFF/ON Journeys (4 Checks)"
echo "======================================================================"
java -cp "$CP" com.fleetrental.EndToEndFlagJourneyChecks

echo "======================================================================"
echo "STAGE 5: Release Artefact Packaging & Checksum Verification"
echo "======================================================================"
JAR_FILE="$OUT_DIR/dist/fleet-rental-system-1.0.0.jar"
jar cf "$JAR_FILE" -C "$OUT_DIR/main-classes" .
if command -v sha256sum >/dev/null 2>&1; then
  CHECKSUM=$(sha256sum "$JAR_FILE" | awk '{print $1}')
else
  CHECKSUM=$(shasum -a 256 "$JAR_FILE" | awk '{print $1}')
fi
echo "OK: Packaged release artefact: $(basename "$JAR_FILE")"
echo "OK: SHA-256: $CHECKSUM"

echo "======================================================================"
echo "ALL 5 CI/CD STAGES PASSED (37/37 AUTOMATED CHECKS + RELEASE ARTEFACT)"
echo "======================================================================"
