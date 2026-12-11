# Deliverable 2.3: Simulated TDD & Arrange-Act-Assert (AAA) Test Suite Specification

## 1. Two Documented Red-Green-Refactor Episodes (Section 7.3)

### Episode 1: Read-Only Availability Enquiry Across Adjacent Half-Open Dates (`US-02`)
* **Target Rule:** Adjacent half-open intervals `[2026-12-10, 2026-12-14)` and `[2026-12-14, 2026-12-18)` on `VEH-101` do **not** overlap and must return `AVAILABLE` without mutating repository state.
* **1. RED:** Arrange Fake repo seeded with `RNT-0001` (`VEH-101`, `[12-10, 12-14)`). Act: `checkAvailability("VEH-101", 2026-12-14, 2026-12-18)`. Assert: `AVAILABLE`, `conflictingRentalId == null`, repo size remains `1`. Fails under naive inclusive overlap (`!end.isBefore(other.start)`), which treats `12-14 == 12-14` as a conflict.
* **2. GREEN:** Implement strict half-open check in `RentalPeriod.overlaps(RentalPeriod other)`: `return this.start.isBefore(other.end) && other.start.isBefore(this.end);`. `2026-12-14.isBefore(2026-12-14)` is `false`, so `checkAvailability` returns `AVAILABLE` with zero writes.
* **3. REFACTOR:** Keep overlap logic solely in `RentalPeriod` and delegate from `RentalRecord.overlaps(...)` so neither coordinator nor repository duplicates date math; re-verify `TC-01`–`TC-04`.

### Episode 2: Past-Date Reservation Guard Using Injected `DateProvider` (`US-01`)
* **Target Rule:** Reject backdated reservations where `start < today`, while permitting `start == today`.
* **1. RED:** Arrange Stub `DateProvider` fixed to `2026-12-10`, empty Fake repo, and `SpyNotificationSender`. Act: `reserveVehicle("CUST-01", INDIVIDUAL, "VEH-101", 2026-12-09, 2026-12-12)`. Assert: `isConfirmed() == false`, `code == "PAST_START_DATE"`, repo size `0`, spy count `0`. Fails in Milestone 1 starter because only `start < end` was checked.
* **2. GREEN:** Inject `DateProvider` via constructor in `FleetRentalCoordinator` and guard right after `RentalPeriod.of(start, end)`: if `candidate.getStart().isBefore(dateProvider.today())`, return `RentalOutcome.rejected("PAST_START_DATE", ...)`.
* **3. REFACTOR:** Wire `SystemDateProvider` exclusively inside `FleetRentalCompositionRoot.createDefault()` so domain code never calls `LocalDate.now()` directly.

---

## 2. Arrange-Act-Assert (AAA) Test Suite Specification Table (12 Cases)

All cases wire `FleetRentalCoordinator` via `FleetRentalCompositionRoot.createWith(fakeRepo, fixedClockStub, notificationDouble)` with **`FIXED_TODAY = 2026-12-10`**.

| ID | Story / Focus | Arrange (Given) | Act (When) | Assert (Then & State Invariance) |
| :-: | :--- | :--- | :--- | :--- |
| **TC-01** | `US-02` Empty Schedule | Empty Fake repo (`0` records). | `checkAvailability("VEH-101", 2026-12-10, 2026-12-14)` | `AVAILABLE`; `conflictingRentalId == null`; repo size `0`. |
| **TC-02** | `US-02` Overlap Conflict | Seeded `RNT-0001` (`VEH-101`, `[12-10, 12-14)`). | `checkAvailability("VEH-101", 2026-12-12, 2026-12-16)` | `UNAVAILABLE`; `conflictingRentalId == "RNT-0001"`; repo size `1`. |
| **TC-03** | `US-02` Adjacent Boundary | Seeded `RNT-0001` (`VEH-101`, `[12-10, 12-14)`). | `checkAvailability("VEH-101", 2026-12-14, 2026-12-18)` | `AVAILABLE`; repo size remains `1`. |
| **TC-04** | `US-02` Equal & Reversed Dates | Seeded `RNT-0001` (`VEH-101`, `[12-10, 12-14)`). | `checkAvailability` with `[12-15, 12-15)` and `[12-18, 12-15)` | Both return `INVALID_PERIOD`; no crash; repo size `1`. |
| **TC-05** | `US-01` Individual Happy Path + Spy | Empty Fake repo; clock `2026-12-10`; Spy sender. | `reserveVehicle("CUST-01", INDIVIDUAL, "VEH-101", 2026-12-10, 2026-12-14)` | `CONFIRMED`; `notificationSent == true`; repo size `1`; Spy called **1x** with `RNT-0001` & `VEH-101`. |
| **TC-06** | `US-01` Individual Exact Cap (7d) | Empty Fake repo; clock `2026-12-10`; Spy sender. | `reserveVehicle("CUST-01", INDIVIDUAL, "VEH-101", 2026-12-10, 2026-12-17)` | `CONFIRMED`; repo size `1`; Spy count `1`. |
| **TC-07** | `US-01` Individual Off-By-One (8d) | Empty Fake repo; clock `2026-12-10`; Spy sender. | `reserveVehicle("CUST-01", INDIVIDUAL, "VEH-101", 2026-12-10, 2026-12-18)` | Rejected `DURATION_EXCEEDED`; repo size `0`; Spy count **`0`**. |
| **TC-08** | `US-01` Individual Quota Cap (2nd) | Seeded 1 active rental for `CUST-01`; Spy count `1`. | `reserveVehicle("CUST-01", INDIVIDUAL, "VEH-202", 2026-12-10, 2026-12-12)` | Rejected `QUOTA_EXCEEDED`; repo size `1`; Spy **`0` new calls**. |
| **TC-09** | `US-01` Corporate Exact (30d/5) & Off-By-One (31d/6th) | Empty Fake repo; clock `2026-12-10`; Spy sender. | Book 5 vehicles for `CORP-01` (30d), then attempt 6th vehicle and a 31d booking for `CORP-02`. | First 5 `CONFIRMED` (Spy `5`); 6th `QUOTA_EXCEEDED`; 31d `DURATION_EXCEEDED`; repo & Spy remain `5`. |
| **TC-10** | `US-01` Past Start Date (Clock Stub) | Empty Fake repo; clock `2026-12-10`; Spy sender. | `reserveVehicle("CUST-01", INDIVIDUAL, "VEH-101", 2026-12-09, 2026-12-12)` | Rejected `PAST_START_DATE`; repo size `0`; Spy count **`0`**. |
| **TC-11** | `US-01` Vehicle Conflict Invariance | Seeded `RNT-0001` (`VEH-101`, `[12-10, 12-14)`). | `reserveVehicle("CORP-01", CORPORATE, "VEH-101", 2026-12-12, 2026-12-15)` | Rejected `VEHICLE_CONFLICT`; repo size `1`; Spy **`0` new calls**. |
| **TC-12** | `US-01` Notification Fault Double | Empty Fake repo; clock `2026-12-10`; `FaultNotificationSender`. | `reserveVehicle("CUST-01", INDIVIDUAL, "VEH-101", 2026-12-10, 2026-12-14)` | `isConfirmed() == true`; `isNotificationSent() == false`; `CONFIRMED_NOTIFICATION_FAILED`; stored (size `1`); Fault invoked **1x** (no hidden retries). |

---

## 3. Test Doubles Specification Table (Section 7.5)

| Test Double Kind | Concrete Double | Replaced Collaborator | Verification Role |
| :--- | :--- | :--- | :--- |
| **1. Stub** | `FixedDateProvider` (`() -> 2026-12-10`) | `DateProvider` | Supplies deterministic `today()` for `TC-10` past-date vs. same-day boundaries without depending on system time. |
| **2. Fake** | `InMemoryRentalRepository` | `RentalRepository` | Working lightweight in-memory store supporting overlap checks, active counts, ID generation, and unmodifiable snapshots. |
| **3. Spy / Mock** | `SpyNotificationSender` | `NotificationSender` | Captures sent `RentalRecord` payloads to prove confirmed bookings notify once (`TC-05`) and rejected bookings notify `0` times (`TC-07`, `TC-08`, `TC-10`, `TC-11`). |
| **4. Fault Double** | `FaultNotificationSender` | `NotificationSender` | Throws `NotificationDeliveryException("SMTP gateway timeout")` and counts attempts to prove `TC-12` persists the booking and makes exactly `1` attempt. |
