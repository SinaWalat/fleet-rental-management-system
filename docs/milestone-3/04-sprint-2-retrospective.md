# Deliverable 3.4: Sprint 2 Review, Pull Request Evidence & Retrospective

## 1. Sprint 2 Workboard & Capacity Actuals vs. Milestone 2 Forecast

### Sprint 2 Workboard Status (Against Definition of Done)

| Task / Deliverable | Description | Owner(s) | Status | DoD Verification Evidence |
| :--- | :--- | :--- | :---: | :--- |
| **D3.1 (Chapter 8)** | Legacy Driver License Adapter (`DriverDirectory`, `LegacyDriverDirectoryAdapter`), `AuditLoggingNotificationDecorator` & Declined Pattern | Sina Walat & Elaf Mustafa | **Done** | Merged in `PR #4`; UML, failure contract table, and `TC-17`–`TC-19` verified in CI. |
| **D3.2 (Chapter 9)** | Strategy vs. State analysis, 5-state `RentalLifecycle` transition table, UML, Observer/Command evaluation | Sina Walat & Elaf Mustafa | **Done** | Merged in `PR #4`; zero public `setStatus(...)`, `TC-13`–`TC-16` verified in CI. |
| **D3.3 (Chapter 10)** | 4-Layer Package Architecture (`ui`, `application`, `domain`, `infrastructure`), 4×4 Matrix, REP/CCP/CRP & ADP/SDP/SAP, Entities vs. VOs | Sina Walat | **Done** | Merged in `PR #5`; Java 17 packages refactored and automated import gate passing. |
| **D3.4 (ADR & Retro)** | `ADR-001-layered-architecture.md` (C.5), Peer PR Reviews (C.8), Sprint 2 Retrospective (C.12) & CI Gate | Elaf Mustafa & Sina Walat | **Done** | Merged in `PR #5`; `./scripts/check.sh` passes all M1–M3 checks on GitHub Actions. |

### Actual Hours Spent vs. Sprint 2 Capacity Forecast (From Milestone 2)

| Capacity Category | Sprint 2 Forecast | Sprint 2 Actual | Variance | Notes |
| :--- | :---: | :---: | :---: | :--- |
| **Sina Walat (Gross Hours)** | 10.0 hrs | 10.0 hrs | 0.0 hrs | Pattern modelling, Java 17 State/Adapter classes, 4-layer package refactor. |
| **Elaf Mustafa (Gross Hours)** | 10.0 hrs | 10.0 hrs | 0.0 hrs | Transition/failure tables, `ADR-001`, PR reviews, and AAA checks `TC-13`–`TC-19`. |
| **Total Gross Capacity** | **20.0 hrs** | **20.0 hrs** | **0.0 hrs** | Matched forecast across the 2-person team. |
| **Coordination & Admin Reserve (20%)** | 4.0 hrs | 3.5 hrs | -0.5 hrs | Merge-before-branching rule from Sprint 1 retro eliminated sync conflicts. |
| **Net Planning Budget** | **16.0 hrs** | **16.5 hrs** | **+0.5 hrs** | |
| **Allocated Task Hours (D3.1–D3.4 + Code)** | 13.0 hrs | 14.0 hrs | +1.0 hr | Extra 1.0 hr used for full Java 17 4-layer refactor + automated import gate. |
| **Uncertainty Buffer** | 3.0 hrs | 2.5 hrs | -0.5 hrs | Absorbed checked-exception fix on `AuditLoggingNotificationDecorator` in PR #4. |

---

## 2. Pull Request Peer Review Records (Template C.8)

### Peer Review 1: Design Patterns — Adapter, Decorator & 5-State Lifecycle (`PR #4`)
* **PR Link:** `https://github.com/SinaWalat/fleet-rental-management-system/pull/4` (`feat/m3-design-patterns` → `main`)
* **Author / Reviewer:** Sina Walat (Author) | Elaf Mustafa (Reviewer)
* **Checks Inspected:** Verified all 20 cells of the 5-state transition table (`REQUESTED`, `CONFIRMED`, `ACTIVE`, `COMPLETED`, `CANCELLED`), confirmed no public `setStatus(...)` exists, verified `LegacyDriverDirectoryAdapter` fails closed on corrupted codes (`ACTIVE|VIP99`) without defaulting to `INDIVIDUAL`, and checked Decorator execution order.
* **Concrete Issue Caught & Resolved:** During PR #4 review and CI verification, `AuditLoggingNotificationDecorator.sendConfirmation(RentalRecord)` rethrew the checked exception `NotificationDeliveryException` without declaring `throws NotificationDeliveryException` on its method signature, causing compilation failure. **Resolution:** Updated the method signature to declare `throws NotificationDeliveryException`, re-ran all 19 AAA checks (`TC-01`–`TC-19`), and pushed commit `fix(patterns): declare checked NotificationDeliveryException on AuditLoggingNotificationDecorator` to restore a green CI gate before merging.
* **CI Gate:** Green (`PASS`).

### Peer Review 2: Four-Layer Package Architecture, `ADR-001` & Automated Dependency Gate (`PR #5`)
* **PR Link:** `https://github.com/SinaWalat/fleet-rental-management-system/pull/5` (`feat/m3-layered-architecture-adr` → `main`)
* **Author / Reviewer:** Elaf Mustafa & Sina Walat (Co-authors / Peer Reviewers)
* **Checks Inspected:** Audited every Java package declaration and `import` statement against the 4×4 Permitted-Dependency Matrix, verified `com.fleetrental.domain` has zero outward dependencies and keeps `RentalLifecycle.transitionTo(...)` package-private, confirmed `FleetRentalCompositionRoot` is the only class in `ui` referencing `infrastructure`, and reviewed `ADR-001` trade-offs.
* **Concrete Improvement Applied:** Verified that `scripts/check.sh` scans `domain/`, `application/`, `infrastructure/`, and `ui/` views for forbidden cross-package imports before compiling, guaranteeing architectural rules are enforced automatically on every future commit.
* **CI Gate:** Green (`PASS`).

---

## 3. Milestone 2 Feedback & Sprint 1 Self-Audit Resolution

*(Note: Formal instructor grading for Milestone 2 is scheduled for Sunday's walkthrough; below are the concrete Milestone 2 retrospective actions and self-audit gaps resolved during Sprint 2.)*
1. **Merge-Before-Branching Discipline (Resolved):** Unlike Sprint 1—where branching PR #3 before merging PR #2 required a manual sync commit—we strictly merged PR #4 into `main` and ran `git pull origin main` before creating PR #5, resulting in zero merge conflicts.
2. **Contract-First AAA Specifications (Resolved):** We completed `01-adapter-and-creational-patterns.md` and `02-strategy-and-state-models.md` (including `TC-13`–`TC-19`) *before* writing Java code, preventing late return-type changes.
3. **Eliminating Flat-Package Coupling Risk (Resolved):** Milestone 2 left all 18 classes in one flat `com.fleetrental` package; Milestone 3 refactored them into four enforced layers (`ui`, `application`, `domain`, `infrastructure`) backed by `ADR-001` and an automated forbidden-import CI check.

---

## 4. Sprint 2 Retrospective (Template C.12)

| Dimension | Evidence-Backed Reflection |
| :--- | :--- |
| **What Went Well** | • Following Sprint 1's merge-before-branching and contract-first rules completely eliminated branch conflicts and late model rework.<br>• GitHub Actions CI immediately caught the missing `throws NotificationDeliveryException` signature in `PR #4` before merge.<br>• Separating classes into 4 real Java packages with an automated forbidden-import check turned our UML dependency diagram into a live verified rule. |
| **What Slowed Us Down** | • Multi-line Mermaid code fences inside shell heredocs briefly caused a terminal paste cutoff on Deliverable 3.1.<br>• Updating cross-package visibility (`public` constructors/ports vs. package-private `transitionTo`) required careful review across all 29 Java files. |
| **Concrete Improvement for Final Milestone / Delivery** | **Pre-Commit Local `./scripts/check.sh` Habit & Live Walkthrough Rehearsal:** Always run `./scripts/check.sh` locally before every `git push` (catching compile/import issues before CI runs), and rehearse a concise end-to-end walkthrough linking `ADR-001`, the 4×4 matrix, the State table, and live CI output. |
