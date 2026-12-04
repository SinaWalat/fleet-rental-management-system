# Deliverable 1.3: Product Backlog, Story Card & Acceptance Examples

## 1. Epics & Ordered Product Backlog (6 Items)

### Product Epics
* **Epic E1 — Domain Integrity & Encapsulation Foundation:** Remove monolith leaks, enforce date-interval invariants, and separate business rules from console output.
* **Epic E2 — Dispatch Availability & Reservation Operations:** Enable dispatch officers to inspect schedules safely and confirm tier-compliant vehicle rentals.
* **Epic E3 — Fleet Schedule Lifecycle & Operations:** Support listing active reservations and releasing vehicles through cancellations or returns.

### Ordered Product Backlog

| Rank | ID | Epic | Type | Title & Summary | Estimate (SP) | Priority Rationale |
| :---: | :---: | :---: | :--- | :--- | :---: | :--- |
| **1** | **EN-01** | E1 | Enabling Item | **Encapsulate Core Domain Model & `RentalPeriod` Value Object:** Replace raw `ArrayList` exposure, isolate `CustomerTier` policies, and enforce `[start, end)` invariants without console output. | 3 | Foundational technical enabler; every user-facing story depends on trustworthy interval validation and encapsulated state. |
| **2** | **US-02** | E2 | User Story | **Inspect Vehicle Availability (Read-Only):** As a dispatch officer, I want to check whether a vehicle is available for `[start, end)` without creating or modifying rentals so I can answer customer enquiries safely. | 3 | **Selected Sprint 1 Vertical Slice.** Thin, low-risk, read-only slice that proves boundary logic (`empty`, `overlap`, `adjacent`, `different vehicle`, `invalid period`) end-to-end. |
| **3** | **US-01** | E2 | User Story | **Reserve Available Fleet Vehicle:** As a dispatch officer, I want to reserve an available vehicle for an Individual or Corporate customer while enforcing tier duration and active quota limits so valid bookings receive structured confirmations. | 5 | Core revenue-generating workflow built immediately on top of validated `EN-01` invariants and `US-02` conflict checks. |
| **4** | **US-03** | E2 | User Story | **View Customer Active Rentals & Remaining Tier Quota:** As a dispatch officer, I want to view a customer's current active rentals and remaining tier slots so I can explain rejections before submitting a booking. | 2 | High dispatch usability value; reduces rejected requests by surfacing quota usage proactively. |
| **5** | **US-04** | E3 | User Story | **Cancel Scheduled Vehicle Reservation:** As a dispatch officer, I want to cancel an active reservation by rental ID so the vehicle and customer quota become available again. | 3 | Essential lifecycle recovery once bookings exist; deferred until core availability and creation are verified. |
| **6** | **US-05** | E3 | User Story | **View Read-Only Vehicle Schedule Snapshot:** As a dispatch officer, I want to inspect a chronologically sorted, unmodifiable schedule for a specific vehicle so I can find the earliest open slot. | 3 | Enhances dispatch speed for heavily booked vehicles without altering core booking invariants. |

---

## 2. INVEST Check on Top User Stories

| Story | Independent | Negotiable | Valuable | Estimable | Small | Testable | Notes |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **US-02** | Pass | Pass | Pass | Pass | Pass (3 SP) | Pass | Can be demonstrated and verified using seeded schedules and `AQ-01`–`AQ-05` before booking UI exists. |
| **US-01** | Pass | Pass | Pass | Pass | Pass (5 SP) | Pass | Clearly bounded to single-vehicle reservation with deterministic `RentalOutcome` confirmation/rejection codes. |
| **US-03** | Pass | Pass | Pass | Pass | Pass (2 SP) | Pass | Small read-only query; easily verified by comparing returned counts against `CustomerTier` caps. |

---

## 3. Selected Sprint 1 Thin Vertical Slice — Story Card (Template C.2)

| Field | Specification |
| :--- | :--- |
| **Story ID & Title** | **US-02: Inspect Vehicle Availability Without Creating or Modifying Rentals** |
| **Target Sprint** | Sprint 1 (First Thin Vertical Slice) |
| **Actor & Value** | **As a** Fleet Dispatch Officer, **I want to** check whether a specific fleet vehicle is available across a requested half-open date interval `[start, end)` without creating or modifying any reservation, **so that** I can give customers accurate availability answers and catch invalid dates before attempting a booking. |
| **In Scope** | • Accept `vehicleId`, `start`, and `end` dates.<br>• Validate `[start, end)` (`start != null`, `end != null`, `start < end`).<br>• Check existing active rentals for that `vehicleId` using half-open overlap logic (`a.start < b.end && b.start < a.end`).<br>• Return a structured, immutable `AvailabilityResult` (`AVAILABLE`, `UNAVAILABLE` with conflicting rental ID, or `INVALID_PERIOD`).<br>• Guarantee zero mutation to `activeRentals`. |
| **Out of Scope** | • Creating, updating, or holding temporary locks on vehicles.<br>• Validating customer tier quotas or maximum duration rules (handled in `US-01` during reservation).<br>• Recommending alternative vehicles or dates (`US-05`). |
| **Confirmed Rules** | • Half-open interval `[start, end)`: pickup date `start` is inclusive; return date `end` is exclusive.<br>• Back-to-back adjacent rentals (`[2026-12-10, 2026-12-14)` and `[2026-12-14, 2026-12-17)`) do **not** overlap and are `AVAILABLE`.<br>• Equal (`start == end`) or reversed (`start > end`) dates must return an identifiable `INVALID_PERIOD` outcome rather than crashing or returning `AVAILABLE`.<br>• Different vehicles never conflict with one another on the same dates. |
| **Temporary Assumptions** | • `vehicleId` string represents a valid vehicle in the single central depot (fleet registry lookup deferred to later milestone).<br>• All active rentals reside in the in-memory `FleetRentalCoordinator`. |
| **Relative Estimate** | **3 Story Points** (estimated ~13 person-hours across specification, OO/Java modeling, test specs, PR review, and walkthrough rehearsal). |

---

## 4. Five Acceptance Examples for US-02 (Template C.3)

### AQ-01: Empty Schedule (Available; State Unchanged)
* **Given:** The coordinator has **0 active rentals** for vehicle `VEH-101` (total active rentals = `0`).
* **When:** The dispatch officer checks availability for `VEH-101` over `[2026-12-10, 2026-12-14)`.
* **Then:** The system returns `AvailabilityResult` with status `AVAILABLE` and no conflicting rental ID.
* **State Afterwards:** Total active rentals remains `0`; no rental records are created or modified.

### AQ-02: Overlapping Interval (Unavailable; State Unchanged)
* **Given:** The coordinator holds **1 active rental**: `RNT-0001` for `VEH-101` over `[2026-12-10, 2026-12-14)` (total active rentals = `1`).
* **When:** The dispatch officer checks availability for `VEH-101` over `[2026-12-12, 2026-12-16)`.
* **Then:** The system returns `AvailabilityResult` with status `UNAVAILABLE` and identifies `RNT-0001` as the conflicting reservation.
* **State Afterwards:** Total active rentals remains `1`, containing only `RNT-0001` with unchanged dates `[2026-12-10, 2026-12-14)`.

### AQ-03: Adjacent Boundary Interval `[start, end)` (Available; State Unchanged)
* **Given:** The coordinator holds **1 active rental**: `RNT-0001` for `VEH-101` over `[2026-12-10, 2026-12-14)` (total active rentals = `1`).
* **When:** The dispatch officer checks availability for `VEH-101` over `[2026-12-14, 2026-12-18)` (new `start` equals existing `end`).
* **Then:** The system returns `AvailabilityResult` with status `AVAILABLE` because half-open intervals `[10, 14)` and `[14, 18)` share no overlapping days.
* **State Afterwards:** Total active rentals remains `1`, containing only `RNT-0001` unchanged.

### AQ-04: Different Vehicle on the Same Dates (Available; State Unchanged)
* **Given:** The coordinator holds **1 active rental**: `RNT-0001` for `VEH-101` over `[2026-12-10, 2026-12-14)` (total active rentals = `1`).
* **When:** The dispatch officer checks availability for a different vehicle `VEH-202` over the exact same dates `[2026-12-10, 2026-12-14)`.
* **Then:** The system returns `AvailabilityResult` with status `AVAILABLE` because `RNT-0001` belongs to `VEH-101`, not `VEH-202`.
* **State Afterwards:** Total active rentals remains `1`, containing only `RNT-0001` unchanged.

### AQ-05: Equal or Reversed Start/End Dates (Invalid Period; State Unchanged)
* **Given:** The coordinator holds **1 active rental**: `RNT-0001` for `VEH-101` over `[2026-12-10, 2026-12-14)` (total active rentals = `1`).
* **When:** The dispatch officer checks availability for `VEH-101` with equal dates `[2026-12-15, 2026-12-15)` **or** reversed dates `[2026-12-18, 2026-12-15)`.
* **Then:** The system returns `AvailabilityResult` with status `INVALID_PERIOD` and a clear reason stating that `start` must be strictly before `end` (minimum 1-day half-open interval).
* **State Afterwards:** Total active rentals remains `1`, containing only `RNT-0001` unchanged; no exception leaks unhandled to the caller.
