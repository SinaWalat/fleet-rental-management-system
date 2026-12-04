# Deliverable 1.2: Initial Object-Oriented Domain Model & Encapsulation Fix

## 1. Starter Monolith Smells & Encapsulation Diagnosis

The baseline monolithic `FleetRentalCoordinator` suffers from four critical object-oriented design defects that break encapsulation and allow invalid domain states:

| Monolith Smell | Why It Violates OO Principles | Encapsulation & Domain Fix |
| :--- | :--- | :--- |
| **1. Raw Mutable `ArrayList` Exposure** | A public getter returns the internal `ArrayList<RentalRecord>` directly, allowing any external caller to call `.clear()`, `.remove()`, or `.add()`—bypassing all quota and overlap checks. | Keep `activeRentals` strictly `private final`. Expose read-only access only via `Collections.unmodifiableList(...)` snapshots (`getActiveRentalsSnapshot()`). |
| **2. Missing Date-Interval Invariant Validation** | Accepting raw `start` and `end` dates without validation permits zero-day (`start == end`) or reversed (`start > end`) rental periods, corrupting overlap checks and duration calculations. | Extract an immutable `RentalPeriod` value object whose factory/constructor rejects `null`, equal, or reversed dates and enforces half-open `[start, end)` semantics. |
| **3. Hardcoded Tier Limits in Coordinator Methods** | Embedding `if (tier.equals("CORPORATE")) ... else ...` inside booking methods creates high coupling, duplicates magic numbers, and forces coordinator edits whenever policies change. | Encapsulate tier rules inside a rich `CustomerTier` enum (`INDIVIDUAL`: 1 active / 7 days max; `CORPORATE`: 5 active / 30 days max) with `allowsDuration(...)` and `allowsConcurrentCount(...)` behavior. |
| **4. Mixed Console Printing & Domain Logic** | Writing `System.out.println(...)` directly inside reservation logic tightly couples business rules to a console UI and prevents deterministic automated testing. | Return structured, immutable value objects (`RentalOutcome` for reservations and `AvailabilityResult` for read-only enquiries) containing status codes and structured details. |

---

## 2. Core Domain Invariants & Ownership

| ID | Domain Invariant | Owning Class |
| :--- | :--- | :--- |
| **INV-1** | Every `RentalPeriod` must satisfy `start != null`, `end != null`, and `start.isBefore(end)` under half-open interval semantics `[start, end)`. | `RentalPeriod` |
| **INV-2** | Once created, a `RentalRecord`'s identity, vehicle, customer, tier, and period cannot be mutated (`final` fields, no setters). | `RentalRecord` |
| **INV-3** | Rental duration must not exceed the customer tier's maximum day cap (`Individual <= 7 days`, `Corporate <= 30 days`). | `CustomerTier` (checked via `FleetRentalCoordinator`) |
| **INV-4** | A customer's active concurrent rentals must not exceed their tier quota (`Individual <= 1`, `Corporate <= 5`). | `CustomerTier` & `FleetRentalCoordinator` |
| **INV-5** | No two active `RentalRecord` instances for the same `vehicleId` may have overlapping `RentalPeriod` intervals (`a.start < b.end && b.start < a.end`). Adjacent intervals `[10, 12)` and `[12, 15)` are valid. | `FleetRentalCoordinator` & `RentalPeriod` |
| **INV-6** | Read-only availability queries (`checkAvailability`) must never add, modify, or remove any `RentalRecord`. | `FleetRentalCoordinator` |

---

## 3. Initial UML Class Diagram

```mermaid
classDiagram
    class FleetRentalCoordinator {
        -List~RentalRecord~ activeRentals
        -int nextRentalSequence
        +checkAvailability(vehicleId: String, start: LocalDate, end: LocalDate) AvailabilityResult
        +reserveVehicle(customerId: String, tier: CustomerTier, vehicleId: String, start: LocalDate, end: LocalDate) RentalOutcome
        +getActiveRentalsSnapshot() List~RentalRecord~
        -countActiveRentalsForCustomer(customerId: String) long
        -findConflictingRental(vehicleId: String, period: RentalPeriod) Optional~RentalRecord~
    }

    class RentalRecord {
        -String rentalId
        -String vehicleId
        -String customerId
        -CustomerTier customerTier
        -RentalPeriod period
        +overlaps(vehicleId: String, candidate: RentalPeriod) boolean
        +getRentalId() String
        +getVehicleId() String
        +getCustomerId() String
        +getCustomerTier() CustomerTier
        +getPeriod() RentalPeriod
    }

    class RentalPeriod {
        -LocalDate start
        -LocalDate end
        +of(start: LocalDate, end: LocalDate) RentalPeriod
        +durationDays() long
        +overlaps(other: RentalPeriod) boolean
        +getStart() LocalDate
        +getEnd() LocalDate
    }

    class CustomerTier {
        <<enumeration>>
        INDIVIDUAL
        CORPORATE
        -int maxConcurrentRentals
        -int maxRentalDays
        +getMaxConcurrentRentals() int
        +getMaxRentalDays() int
        +allowsDuration(days: long) boolean
        +allowsConcurrentCount(currentActive: long) boolean
    }

    class RentalOutcome {
        -boolean confirmed
        -String code
        -String message
        -RentalRecord rentalRecord
        +confirmed(record: RentalRecord) RentalOutcome
        +rejected(code: String, message: String) RentalOutcome
        +isConfirmed() boolean
        +getCode() String
        +getMessage() String
        +getRentalRecord() RentalRecord
    }

    class AvailabilityResult {
        -String status
        -String vehicleId
        -String conflictingRentalId
        -String detail
        +available(vehicleId: String, period: RentalPeriod) AvailabilityResult
        +unavailable(vehicleId: String, conflictingRentalId: String, detail: String) AvailabilityResult
        +invalidPeriod(vehicleId: String, detail: String) AvailabilityResult
        +getStatus() String
        +getVehicleId() String
        +getConflictingRentalId() String
        +getDetail() String
    }

    FleetRentalCoordinator "1" *-- "0..*" RentalRecord : owns & encapsulates
    RentalRecord "1" *-- "1" RentalPeriod : spans
    RentalRecord "1" --> "1" CustomerTier : governed by
    FleetRentalCoordinator ..> RentalPeriod : constructs & validates
    FleetRentalCoordinator ..> CustomerTier : enforces limits
    FleetRentalCoordinator ..> RentalOutcome : returns
    FleetRentalCoordinator ..> AvailabilityResult : returns
```

---

## 4. Scenario Responsibility Walkthrough

### Scenario A: Valid Reservation Request
**Request:** Dispatch officer calls `reserveVehicle("CUST-01", CustomerTier.INDIVIDUAL, "VEH-101", 2026-12-10, 2026-12-14)` when `VEH-101` has an existing rental on `[2026-12-06, 2026-12-10)` and `CUST-01` has `0` active rentals.

1. **`RentalPeriod.of(2026-12-10, 2026-12-14)`** validates **INV-1** (`start != null`, `end != null`, `2026-12-10 < 2026-12-14`) and creates an immutable 4-day period `[2026-12-10, 2026-12-14)`.
2. **`CustomerTier.INDIVIDUAL.allowsDuration(4)`** validates **INV-3** (`4 <= 7` days → passes).
3. **`FleetRentalCoordinator`** counts active rentals for `"CUST-01"` (`0`) and calls **`CustomerTier.INDIVIDUAL.allowsConcurrentCount(0)`**, validating **INV-4** (`0 < 1` → passes).
4. **`FleetRentalCoordinator`** checks all stored `RentalRecord` entries for `"VEH-101"` via **`RentalRecord.overlaps("VEH-101", candidate)`**, which delegates to **`RentalPeriod.overlaps(...)`**. Because `2026-12-06 < 2026-12-14` is true while `2026-12-10 < 2026-12-10` is false (adjacent boundary), no conflict exists (**INV-5** passes).
5. **`FleetRentalCoordinator`** instantiates an immutable **`RentalRecord`** (**INV-2**), appends it to its private `activeRentals` list, and returns **`RentalOutcome.confirmed(record)`** with code `CONFIRMED`.

### Scenario B: Conflicting Reservation Request
**Request:** Dispatch officer calls `reserveVehicle("CUST-02", CustomerTier.CORPORATE, "VEH-101", 2026-12-12, 2026-12-16)` while `"VEH-101"` is already booked on `[2026-12-10, 2026-12-14)` (`RNT-0002`).

1. **`RentalPeriod.of(2026-12-12, 2026-12-16)`** validates **INV-1** (valid 4-day interval).
2. **`CustomerTier.CORPORATE`** validates **INV-3** (`4 <= 30` days) and **INV-4** (active count `< 5`).
3. **`FleetRentalCoordinator`** invokes `findConflictingRental("VEH-101", candidate)`. On `RNT-0002`, **`RentalRecord.overlaps(...)`** delegates to **`RentalPeriod.overlaps(...)`**, which evaluates `2026-12-10 < 2026-12-16 && 2026-12-12 < 2026-12-14` → **`true`** (overlap detected on Dec 12–14).
4. **`FleetRentalCoordinator`** protects **INV-5** by refusing to mutate `activeRentals` and returns **`RentalOutcome.rejected("VEHICLE_CONFLICT", "VEH-101 is already reserved by RNT-0002 during [2026-12-10, 2026-12-14)")`**. Repository state remains completely unchanged.
