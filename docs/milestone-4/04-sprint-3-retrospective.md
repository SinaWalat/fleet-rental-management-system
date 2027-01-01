# Deliverable 4.4: Sprint 3 Review, Pull Request Evidence & Final Retrospective

## 1. Sprint 3 Workboard & Capacity Actuals

| Task / Deliverable | Description | Owner(s) | Status | DoD Verification Evidence |
| :--- | :--- | :--- | :---: | :--- |
| **D4.1 (Chapter 11)** | `LegacyLateReturnFineReport` diagnosis, 6 Characterisation tests (`CT-01`–`CT-06`), `SD-01` log, clock seam, `LateReturnFineCalculator` | Sina Walat & Elaf Mustafa | **Done** | Merged in `PR #6`; public signature preserved; `SD-01` pinned in `CT-06`. |
| **D4.2 (Chapter 12)** | Measurement Contract, empirical PR #1–#5 flow metrics, velocity misuse analysis, CR-01 change-impact & UML footprint | Elaf Mustafa & Sina Walat | **Done** | Merged in `PR #6`; verified 30/34 existing classes untouched (88%). |
| **D4.3 (Chapter 13)** | 8 real Boundary Contract tests (`BC-01`–`BC-08`), 4 Flag OFF/ON E2E journeys (`E2E-01`–`E2E-04`), rollback/retirement plan, 5-Stage CI/CD pipeline | Sina Walat & Elaf Mustafa | **Done** | Merged in `PR #7`; `./scripts/check.sh` runs all 5 stages cleanly in GitHub Actions. |
| **D4.4 (`ADR-002` & Retro)** | `ADR-002-injected-change-and-flag.md` (C.5), PR #6/#7 reviews (C.8), M3 audit resolution & Sprint 3 Retro (C.12) | Elaf Mustafa & Sina Walat | **Done** | Merged in `PR #7`; 37 total automated checks + release artefact packaged in Stage 5. |

### Sprint 3 Capacity Actuals vs. Forecast
* **Gross Capacity:** 20.0 hrs (Sina 10.0 hrs, Elaf 10.0 hrs) | **Admin Reserve (20%):** 3.5 hrs actual (4.0 hrs forecast) | **Planned Tasks:** 14.5 hrs actual (13.0 hrs forecast — absorbed by 3.0 hr uncertainty buffer, leaving 2.0 hrs unused).

---

## 2. Pull Request Peer Review Records (Template C.8)

### Peer Review 1: Legacy Seam Refactoring, Characterisation Suite & Flow Metrics (`PR #6`)
* **PR Link:** `https://github.com/SinaWalat/fleet-rental-management-system/pull/6` (`feat/m4-legacy-and-flow` → `main`)
* **Author / Reviewer:** Sina Walat (Author) | Elaf Mustafa (Reviewer)
* **Checks Inspected:** Verified `LegacyLateReturnFineReport.generateReport(List)` public signature stayed 100% unchanged, verified the package-private clock seam is only visible inside `com.fleetrental.infrastructure`, confirmed `SD-01` (`TEMP_PERMIT` hitting the fallback `else` branch at `$40/day`) was pinned in `CT-06` rather than silently fixed, and verified PR #1–#5 flow timestamps.
* **CI Gate:** Green (`PASS`).

### Peer Review 2: CR-01 Extension, Feature Flag, Boundary/E2E Suites & 5-Stage CI (`PR #7`)
* **PR Link:** `https://github.com/SinaWalat/fleet-rental-management-system/pull/7` (`feat/m4-cr01-flag-and-cicd` → `main`)
* **Author / Reviewer:** Elaf Mustafa & Sina Walat (Co-authors / Peer Reviewers)
* **Checks Inspected:** Verified `RentalPolicy` stayed stateless and pure (no file I/O added), verified `temp.permit.enabled` defaults to `false` and short-circuits before touching `FileInsuranceWaiverAdapter` (`E2E-01`), verified `BC-01`–`BC-08` execute against real temporary CSV/TSV files (no mocked file parsers), confirmed 4×4 forbidden-import gate passes in Stage 1, and confirmed Stage 5 produces a release JAR + SHA-256 checksum.
* **CI Gate:** Green (`PASS` across all 5 pipeline stages — 37/37 checks passing).

---

## 3. Milestone 3 Self-Audit Resolution
1. **Local Pre-Push `./scripts/check.sh` Discipline (Resolved):** Following Sprint 2's retrospective action, we ran `./scripts/check.sh` locally before every push in PR #6 and PR #7, resulting in zero failed GitHub Actions runs across Sprint 3.
2. **Real Integration & E2E Coverage Beyond Unit Tests (Resolved):** Milestone 3 verified unit and pattern logic (`TC-01`–`TC-19`); Milestone 4 added legacy characterisation tests (`CT-01`–`CT-06`), real filesystem boundary tests (`BC-01`–`BC-08`), and Flag OFF/ON end-to-end journeys (`E2E-01`–`E2E-04`) orchestrated by a 5-stage CI pipeline.

---

## 4. Sprint 3 Retrospective (Template C.12)

| Dimension | Evidence-Backed Reflection |
| :--- | :--- |
| **What Went Well** | • Absorbing Week 11's `CR-01` (`TEMP_PERMIT` + external CSV/TSV register + feature flag) left **30 of 34 existing classes 100% untouched**—validating our Milestone 2–3 SOLID and 4-layer investment.<br>• Pinning `LegacyLateReturnFineReport` with `CT-01`–`CT-06` behind a package-private clock seam let us extract `LateReturnFineCalculator` with zero regressions.<br>• Running `./scripts/check.sh` locally before pushing delivered 100% first-try green CI runs in Sprint 3. |
| **What Slowed Us Down** | • Designing backward-compatible `FleetRentalCoordinator` overloads so all 19 Milestone 2–3 tests (`TC-01`–`TC-19`) stayed completely unbroken alongside CR-01's `vehicleClass` parameter took careful constructor review. |
| **Final Takeaway for Future Projects** | **Architecture Pays Off at Change Time:** Investing early in narrow DIP ports, pure domain logic, automated import gates, and WIP-limited PRs makes late requirement changes (`CR-01`) safe, fast, and reversible via feature flags. |
