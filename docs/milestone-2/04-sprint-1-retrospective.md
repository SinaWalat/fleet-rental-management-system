# Deliverable 2.4: Sprint 1 Review, Pull Request Evidence & Retrospective

## 1. Updated Sprint 1 Workboard & Capacity Actuals vs. Forecast

### Sprint 1 Workboard Status (Against Definition of Done)

| Task / Story ID | Description | Owner(s) | Status | DoD Verification Evidence |
| :--- | :--- | :--- | :---: | :--- |
| **EN-01** | SOLID Refactoring (`RentalPolicy`, ISP/DIP interfaces, `FleetRentalCompositionRoot`) | Sina Walat | **Done** | Merged in `PR #2`; UML & contracts in `01` & `02`. |
| **US-02** | Read-Only Vehicle Availability Enquiry (`[start, end)` boundaries, state invariance) | Sina Walat & Elaf Mustafa | **Done** | Verified via `TC-01`–`TC-04` and snapshot immutability checks. |
| **US-01** | Core Vehicle Reservation MVP (`Individual` & `Corporate`, `DateProvider`, `NotificationSender`) | Sina Walat & Elaf Mustafa | **Done** | Verified via `TC-05`–`TC-12` covering limits, past-date guard, conflicts, and fault handling. |
| **T-03 / T-04** | 12-Case AAA Test Suite, 4 Test Doubles & Peer PR Reviews | Elaf Mustafa & Sina Walat | **Done** | Merged in `PR #3`; `./scripts/check.sh` passes in GitHub Actions CI. |

### Actual Hours Spent vs. Milestone 1 Capacity Forecast

| Capacity Category | M1 Forecast | Sprint 1 Actual | Variance | Notes |
| :--- | :---: | :---: | :---: | :--- |
| **Sina Walat (Gross Hours)** | 10.0 hrs | 10.5 hrs | +0.5 hrs | Extra 0.5 hr for `FleetRentalCompositionRoot` and partial-failure policy. |
| **Elaf Mustafa (Gross Hours)** | 10.0 hrs | 9.5 hrs | -0.5 hrs | Plain-Java `FleetRentalChecks` avoided external test framework setup. |
| **Total Gross Capacity** | **20.0 hrs** | **20.0 hrs** | **0.0 hrs** | Matched total planned team hours. |
| **Coordination & Admin Reserve (20%)** | 4.0 hrs | 3.5 hrs | -0.5 hrs | Async check-ins and CI gate cut manual tracking time. |
| **Net Planning Budget** | **16.0 hrs** | **16.5 hrs** | **+0.5 hrs** | |
| **Allocated Task Hours (`T-01`–`T-04`)** | 13.0 hrs | 14.5 hrs | +1.5 hrs | Expanding from 5 examples to 12 AAA cases + 4 doubles took +1.5 hrs. |
| **Uncertainty Buffer** | 3.0 hrs | 2.0 hrs | -1.0 hr | Absorbed boundary/fault cases and local macOS permission recovery. |

### Sprint 2 Forecast (Weeks 7–9 — Lifecycle Operations & Persistence Adapter)
* **Planned Capacity:** `20.0 hrs` gross → `4.0 hrs` (20%) Admin Reserve → **`16.0 hrs` Net Budget** (`13.0 hrs` tasks + `3.0 hrs` buffer).
* **Target Backlog (`US-03`, `US-04`, `US-05`):**
  1. **`US-03` (2 SP — ~3.0 hrs):** Customer active count and remaining tier quota query.
  2. **`US-04` (3 SP — ~4.5 hrs):** Cancel active reservation by `rentalId` and emit cancellation audit notice.
  3. **`US-05` (3 SP — ~3.5 hrs):** Chronologically sorted read-only vehicle schedule snapshot.
  4. **AAA Tests, PR Reviews & Demo Prep (~2.0 hrs):** Add cancellation/quota AAA specs and rehearse walkthrough.

---

## 2. Pull Request Peer Review Records (Template C.8)

### Peer Review 1: SOLID Architecture, Narrow Interfaces & Composition Root (`PR #2`)
* **PR Link:** `https://github.com/SinaWalat/fleet-rental-management-system/pull/2` (`feat/m2-solid-architecture` → `main`)
* **Author / Reviewer:** Sina Walat (Author) | Elaf Mustafa (Reviewer)
* **Concrete Improvement Identified:** Elaf flagged that storing the injected `Map<CustomerTier, RentalPolicy>` reference directly inside `FleetRentalCoordinator` allowed external callers to mutate or remove tier policies after construction. **Resolution:** Updated constructor to defensively copy into a private `EnumMap` wrapped in `Collections.unmodifiableMap(...)` and verified non-throwing `Optional<PolicyViolation>` LSP contracts.
* **CI Gate:** Green (`PASS`).

### Peer Review 2: Simulated TDD Episodes, 12 AAA Cases & Test Doubles (`PR #3`)
* **PR Link:** `https://github.com/SinaWalat/fleet-rental-management-system/pull/3` (`test/m2-tdd-and-retrospective` → `main`)
* **Author / Reviewer:** Elaf Mustafa & Sina Walat (Co-authors / Peer Reviewers)
* **Concrete Improvement Identified:** Reviewing `TC-12` (`FaultNotificationSender`), Sina noted that asserting `isConfirmed() == true` alone did not prove the coordinator avoided hidden retries. **Resolution:** Added an `attempts()` counter to `FaultNotificationSender` and asserted `assertEqual(1, faultDouble.attempts(), ...)` alongside `CONFIRMED_NOTIFICATION_FAILED`.
* **CI Gate:** Green (`PASS`).

---

## 3. Sprint 1 Retrospective (Template C.12)

| Dimension | Evidence-Backed Reflection |
| :--- | :--- |
| **What Went Well** | • Extracting `RentalPolicy`, `DateProvider`, `RentalRepository`, and `NotificationSender` (`PR #2`) let all 12 AAA checks (`TC-01`–`TC-12`) run deterministically in milliseconds.<br>• GitHub Actions (`scripts/check.sh`) enforced Markdown completeness and Java 17 compilation on every PR. |
| **What Slowed Us Down** | • Oversized multi-file terminal pastes truncated `FleetRentalChecks.java` once, and branching Branch 2 before merging PR #2 required a sync commit.<br>• Adding `isNotificationSent()` to `RentalOutcome` happened late after designing `TC-12`. |
| **Concrete Improvement for Sprint 2** | **Contract-First AAA Specs & Merge-Before-Branching Discipline:** In Sprint 2, finalize the AAA outcome/fault table before coding, commit one small deliverable per atomic commit, and always merge + `git pull origin main` before creating the next feature branch. |
