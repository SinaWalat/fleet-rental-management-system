# Deliverable 1.4: Wireframes & Capacity-Aware Sprint 1 Task Breakdown

## 1. Three Low-Fidelity Wireframes

### View A — Submit a Booking Request (`US-01`)

```text
+-------------------------------------------------------------------+
| FLEET RENTAL DISPATCH  |  [Check Availability]  [New Reservation] |
+-------------------------------------------------------------------+
| NEW VEHICLE RESERVATION REQUEST                                   |
|                                                                   |
| Customer ID     : [ CUST-01                  ]                    |
| Customer Tier   : (o) Individual Member (Max 1 active, 7 days)    |
|                   ( ) Corporate Account (Max 5 active, 30 days)   |
|                                                                   |
| Vehicle ID      : [ VEH-101                  ]                    |
| Pickup Date     : [ 2026-12-10 ]  (inclusive: start)              |
| Return Date     : [ 2026-12-14 ]  (exclusive: end)                |
|                                                                   |
| Rule Note: Interval uses [start, end) semantics (start < end).    |
|                                                                   |
| [ Check Availability First ]         [ Submit Booking Request ]   |
+-------------------------------------------------------------------+
```

| UI Element | Input / Binding | Domain Validation Triggered |
| :--- | :--- | :--- |
| `Customer ID` & `Tier` | `customerId`, `CustomerTier` | Enforces active quota (`1` or `5`) and max duration (`7` or `30` days). |
| `Vehicle ID` | `vehicleId` | Scopes overlap check to the selected vehicle only. |
| `Pickup` & `Return Date` | `start`, `end` (`LocalDate`) | Constructs `RentalPeriod.of(start, end)` enforcing `start < end`. |

---

### View B — Request Confirmation / Rejection Outcome (`US-01`)

**State B1: Confirmed Reservation**
```text
+-------------------------------------------------------------------+
| RESERVATION OUTCOME                                    [CONFIRMED]|
+-------------------------------------------------------------------+
| Rental ID       : RNT-0002                                        |
| Customer        : CUST-01 (INDIVIDUAL)                            |
| Vehicle         : VEH-101                                         |
| Rental Period   : [2026-12-10, 2026-12-14)  (4 days)              |
| Status Message  : Reservation confirmed and added to schedule.    |
|                                                                   |
| [ New Request ]                       [ View Vehicle Schedule ]   |
+-------------------------------------------------------------------+
```

**State B2: Rejected Reservation**
```text
+-------------------------------------------------------------------+
| RESERVATION OUTCOME                                     [REJECTED]|
+-------------------------------------------------------------------+
| Rejection Code  : VEHICLE_CONFLICT                                |
| Requested Span  : VEH-101 | [2026-12-12, 2026-12-16)              |
| Reason          : VEH-101 is already reserved by RNT-0002 during  |
|                   [2026-12-10, 2026-12-14).                       |
| System State    : No booking created; active schedule unchanged.  |
|                                                                   |
| [ Edit Dates ]                        [ Check Availability ]      |
+-------------------------------------------------------------------+
```

---

### View C — Read-Only Availability Enquiry (`US-02` — Sprint 1 Vertical Slice)

```text
+-------------------------------------------------------------------+
| READ-ONLY AVAILABILITY ENQUIRY  (No bookings created or modified) |
+-------------------------------------------------------------------+
| Vehicle ID      : [ VEH-101                  ]                    |
| Start Date      : [ 2026-12-14 ]  (inclusive)                     |
| End Date        : [ 2026-12-18 ]  (exclusive)                     |
|                                                                   |
|                         [ Check Availability ]                    |
+-------------------------------------------------------------------+
| ENQUIRY RESULT                                                    |
| Status          : AVAILABLE  (or UNAVAILABLE / INVALID_PERIOD)    |
| Conflict Ref    : None       (e.g., RNT-0001 if unavailable)      |
| Detail          : VEH-101 is available for [2026-12-14, 2026-12-18)|
| State Guarantee : Read-only check; active rental count unchanged. |
+-------------------------------------------------------------------+
```

---

## 2. Capacity-Aware Sprint 1 Task Breakdown (Template C.6)

**Selected Vertical Slice:** `US-02` — Read-Only Vehicle Availability Enquiry (built on `EN-01` core encapsulation).  
**Sprint Duration:** 1 Week (Sprint 1).

### Team Capacity & Net Planning Budget

| Team Member | Role Focus | Realistic Gross Hours | Notes |
| :--- | :--- | :---: | :--- |
| **Sina Walat** | Domain Modeling, Java Implementation & Repo/CI | 10.0 hrs | Realistic weekly effort alongside other MSc modules and work. |
| **Elaf Mustafa** | Acceptance Contracts, AAA Test Specs & QA Review | 10.0 hrs | Realistic weekly effort alongside other MSc modules. |
| **Total Gross Capacity** | | **20.0 hrs** | |
| **Less: Coordination & Admin Reserve (20%)** | Standups, Git branching, PR logistics, Moodle packaging | **-4.0 hrs** | Explicit 20% non-building overhead reserve. |
| **Net Planning Budget** | Available capacity for Sprint 1 tasks + buffer | **16.0 hrs** | |

### Sprint 1 Task Allocation & Uncertainty Buffer

| Task ID | Task Category | Description | Owner(s) | Est. Hours |
| :---: | :--- | :--- | :--- | :---: |
| **T-01** | **Contract & Examples Refinement** | Finalize `AvailabilityResult` contract, half-open `[start, end)` boundary rules, and `AQ-01`–`AQ-05` expected outputs. | Elaf Mustafa (Lead), Sina Walat | 2.5 hrs |
| **T-02** | **OO Modelling & Java 17 Implementation** | Align UML with encapsulated Java 17 classes (`RentalPeriod`, `CustomerTier`, `RentalRecord`, `AvailabilityResult`, `FleetRentalCoordinator`). | Sina Walat | 4.5 hrs |
| **T-03** | **AAA Test Specification & Checks** | Write Arrange-Act-Assert specifications and plain-Java boundary checks proving `AQ-01`–`AQ-05` and zero state mutation. | Elaf Mustafa | 3.5 hrs |
| **T-04** | **Peer PR Review & Walkthrough Rehearsal** | Conduct Pull Request review (Template C.8), verify CI gate pass, and rehearse the team in-class walkthrough. | Sina Walat & Elaf Mustafa | 2.5 hrs |
| **Subtotal** | **Allocated Task Hours** | | | **13.0 hrs** |
| **Buffer** | **Unallocated Uncertainty Buffer** | Reserved for unexpected boundary edge cases, CI fixes, or rubric clarifications without overcommitting. | Team | **3.0 hrs** |
| **Total** | **Net Planning Budget Check** | `13.0 hrs allocated + 3.0 hrs buffer = 16.0 hrs` | | **16.0 hrs** |
