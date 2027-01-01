# Fleet Rental Management System (SE506)

**Team:** Sina Walat & Elaf Mustafa  
**Course:** SE506 — Object Oriented Development and Agile Practices (UKH)

## Milestones Delivered (Milestones 1–4)
* **Milestone 1 (Foundation & Encapsulation):** Vision, scope boundaries, encapsulated 6-class UML model, 5 Given/When/Then acceptance examples, Views A–C wireframes, Sprint 1 capacity plan, DoD, and Kanban WIP policy (`docs/milestone-1/`).
* **Milestone 2 (SOLID & TDD):** Code-smell analysis, `RentalPolicy` (SRP/OCP/LSP), narrow ISP/DIP ports (`RentalRepository`, `DateProvider`, `NotificationSender`), `FleetRentalCompositionRoot`, partial-failure policy, 2 Red-Green-Refactor cycles, 12 AAA checks (`TC-01`–`TC-12`) with 4 Test Doubles, and Sprint 1 Retrospective (`docs/milestone-2/`).
* **Milestone 3 (Design Patterns & 4-Layer Architecture):** `LegacyDriverDirectoryAdapter`, `AuditLoggingNotificationDecorator`, declined Abstract Factory justification, 5-state `RentalLifecycle` (zero public `setStatus`), 7 AAA pattern checks (`TC-13`–`TC-19`), 4-layer package refactor (`domain`, `application`, `infrastructure`, `ui`), `docs/ADR-001-layered-architecture.md`, and Sprint 2 Retrospective (`docs/milestone-3/`).
* **Milestone 4 (Legacy Refactoring, Flow Metrics, CR-01 & 5-Stage CI/CD):**
  * **Legacy Characterisation & Seam:** Refactored `LegacyLateReturnFineReport` behind a package-private clock seam with `LateReturnFineCalculator`, 6 characterisation checks (`CT-01`–`CT-06`), and Suspected Defect `SD-01` log (`docs/milestone-4/01-legacy-characterisation-and-seam.md`).
  * **Empirical Flow Metrics & CR-01 Impact:** Measurement contract, PR #1–#5 Lead/Cycle Time metrics, velocity misuse analysis, and UML Change-Footprint proving 30/34 existing classes remain 100% untouched (`docs/milestone-4/02-flow-metrics-and-change-impact.md`).
  * **CR-01 Extension, Feature Flag & 5-Stage CI/CD:** `TempPermitRentalPolicy` (1 car / 3 days), `InsuranceWaiverGate`, real CSV/TSV `FileInsuranceWaiverAdapter`, `temp.permit.enabled` flag (default OFF), 8 real boundary tests (`BC-01`–`BC-08`), 4 E2E Flag OFF/ON journeys (`E2E-01`–`E2E-04`), `docs/ADR-002-injected-change-and-flag.md`, and Sprint 3 Retrospective (`docs/milestone-4/03-boundary-tests-flag-and-cicd.md`, `04-sprint-3-retrospective.md`).

## Five-Stage Automated Verification Pipeline
Run all 5 CI/CD stages locally (Docs & 4×4 Forbidden-Import Gate → 25 Unit/Pattern/Legacy Checks → 8 Real CSV/TSV Boundary Checks → 4 E2E Flag OFF/ON Journeys → Release JAR & SHA-256 Packaging):

    ./scripts/check.sh
