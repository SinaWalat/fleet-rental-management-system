# Deliverable 2.1: Code-Smell Diagnosis & SRP / OCP / LSP Design Model

## 1. Change-Pressure & Structural Code-Smell Analysis (Section 5.1)

Although Milestone 1 fixed raw `ArrayList` exposure and extracted `RentalPeriod`, the Milestone 1 `FleetRentalCoordinator` still bundles multiple unrelated responsibilities. Analyzing how real fleet dispatch requirements evolve reveals **four distinct reasons to change (change pressures)** and **four structural design smells**:

### Four Distinct Reasons to Change (Change Pressures)

| # | Change Pressure | Stakeholder / Trigger | Why It Forces Edits to `FleetRentalCoordinator` |
| :-: | :--- | :--- | :--- |
| **CP-1** | **Customer Tier Business Rules** | Fleet Operations / Commercial Team adds a new tier (e.g., `VIP_FLEET`, `GOVERNMENT`) or changes duration/quota rules (e.g., peak-season caps). | `FleetRentalCoordinator` directly orchestrates hardcoded `CustomerTier` enum checks instead of delegating to a pluggable policy abstraction. |
| **CP-2** | **Persistence & State Storage** | Infrastructure Team migrates from an in-memory `ArrayList` to PostgreSQL or Firestore (Decision Note 1 revisit trigger). | `FleetRentalCoordinator` directly instantiates and mutates a `private final List<RentalRecord>` and generates sequential IDs internally. |
| **CP-3** | **Notification & Audit Output** | Dispatch & Customer Support require confirmation emails, SMS alerts, or audit logs whenever a booking is confirmed. | Adding outbound notification calls inside `reserveVehicle(...)` couples domain coordination to I/O delivery mechanics and failure handling. |
| **CP-4** | **Time & Date Validation Rules** | Operations enforces "no backdated bookings before today" and requires deterministic testing across date boundaries. | Calling `LocalDate.now()` directly inside the coordinator makes time-sensitive rules untestable and couples business logic to the system clock. |

### Four Structural Design Smells in the Starter Coordinator

| # | Design Smell | Location in Starter Model | Structural Impact |
| :-: | :--- | :--- | :--- |
| **SM-1** | **God Class / Bloated Coordinator** | `FleetRentalCoordinator` | Simultaneously handles input validation, tier policy checks, schedule persistence, ID generation, conflict detection, and outcome formatting. |
| **SM-2** | **Long Method** | `FleetRentalCoordinator.reserveVehicle(...)` | Single 45+ line method mixes null-checks, interval creation, duration validation, quota counting, conflict lookup, ID formatting, and storage insertion. |
| **SM-3** | **Divergent Change** | `FleetRentalCoordinator` | One class must be opened and modified for four unrelated reasons (tier policies, storage engine, notification output, and date/clock rules). |
| **SM-4** | **Primitive Obsession & Rigid Enum Coupling** | `CustomerTier` & raw `String` status/error codes (`"VEHICLE_CONFLICT"`, `"QUOTA_EXCEEDED"`) | Encoding policy logic inside a closed `enum` prevents adding tier-specific behavior (such as corporate lead-time rules) without editing existing code; raw strings allow silent typos across layers. |

---

## 2. SRP & OCP Refactoring Model (Sections 5.2–5.3)

To satisfy the **Single Responsibility Principle (SRP)** and **Open/Closed Principle (OCP)**, tier-specific validation rules are extracted out of `FleetRentalCoordinator` into a dedicated `RentalPolicy` interface with concrete implementations (`IndividualRentalPolicy`, `CorporateRentalPolicy`). Adding a third customer tier later requires adding a new `RentalPolicy` class and registering it in the Composition Root—without modifying `FleetRentalCoordinator`.

### Before UML Class Diagram (Milestone 1 Starter)

```mermaid
classDiagram
    class FleetRentalCoordinator {
        -List~RentalRecord~ activeRentals
        -int nextRentalSequence
        +checkAvailability(vehicleId: String, start: LocalDate, end: LocalDate) AvailabilityResult
        +reserveVehicle(customerId: String, tier: CustomerTier, vehicleId: String, start: LocalDate, end: LocalDate) RentalOutcome
        +getActiveRentalsSnapshot() List~RentalRecord~
    }

    class CustomerTier {
        <<enumeration>>
        INDIVIDUAL
        CORPORATE
        -int maxConcurrentRentals
        -int maxRentalDays
        +allowsDuration(days: long) boolean
        +allowsConcurrentCount(currentActive: long) boolean
    }

    class RentalRecord {
        -String rentalId
        -String vehicleId
        -String customerId
        -CustomerTier customerTier
        -RentalPeriod period
    }

    class RentalPeriod {
        -LocalDate start
        -LocalDate end
    }

    FleetRentalCoordinator *-- RentalRecord : stores directly in ArrayList
    FleetRentalCoordinator --> CustomerTier : hardcoded tier checks
    RentalRecord *-- RentalPeriod
    RentalRecord --> CustomerTier
```

### After UML Class Diagram (Milestone 2 SOLID Refactoring)

```mermaid
classDiagram
    class FleetRentalCoordinator {
        -RentalRepository repository
        -Map~CustomerTier, RentalPolicy~ policies
        -DateProvider dateProvider
        -NotificationSender notificationSender
        +checkAvailability(vehicleId: String, start: LocalDate, end: LocalDate) AvailabilityResult
        +reserveVehicle(customerId: String, tier: CustomerTier, vehicleId: String, start: LocalDate, end: LocalDate) RentalOutcome
        +getActiveRentalsSnapshot() List~RentalRecord~
    }

    class RentalPolicy {
        <<interface>>
        +tier() CustomerTier
        +maxConcurrentRentals() int
        +maxRentalDays() int
        +validate(period: RentalPeriod, currentActiveRentals: long) Optional~PolicyViolation~
    }

    class IndividualRentalPolicy {
        +tier() CustomerTier
        +maxConcurrentRentals() int
        +maxRentalDays() int
        +validate(period: RentalPeriod, currentActiveRentals: long) Optional~PolicyViolation~
    }

    class CorporateRentalPolicy {
        +tier() CustomerTier
        +maxConcurrentRentals() int
        +maxRentalDays() int
        +validate(period: RentalPeriod, currentActiveRentals: long) Optional~PolicyViolation~
    }

    class PolicyViolation {
        -String code
        -String message
        +getCode() String
        +getMessage() String
    }

    class RentalRepository {
        <<interface>>
        +findConflict(vehicleId: String, period: RentalPeriod) Optional~RentalRecord~
        +countActiveByCustomer(customerId: String) long
        +nextRentalId() String
        +save(record: RentalRecord) void
        +findAllSnapshot() List~RentalRecord~
    }

    class DateProvider {
        <<interface>>
        +today() LocalDate
    }

    class NotificationSender {
        <<interface>>
        +sendConfirmation(record: RentalRecord) void
    }

    class RentalPeriod {
        -LocalDate start
        -LocalDate end
        +of(start: LocalDate, end: LocalDate) RentalPeriod
        +durationDays() long
        +overlaps(other: RentalPeriod) boolean
    }

    class RentalRecord {
        -String rentalId
        -String vehicleId
        -String customerId
        -CustomerTier customerTier
        -RentalPeriod period
    }

    RentalPolicy <|.. IndividualRentalPolicy
    RentalPolicy <|.. CorporateRentalPolicy
    RentalPolicy ..> PolicyViolation : returns optional violation
    RentalPolicy ..> RentalPeriod : inspects
    FleetRentalCoordinator --> RentalPolicy : delegates tier rules via map
    FleetRentalCoordinator --> RentalRepository : persists & queries state
    FleetRentalCoordinator --> DateProvider : checks current date
    FleetRentalCoordinator --> NotificationSender : emits confirmation
    RentalRepository ..> RentalRecord : stores
    RentalRecord *-- RentalPeriod
```

### Responsibility Allocation Table

| Class / Interface | Single Responsibility (SRP) | Open/Closed Extension Point (OCP) |
| :--- | :--- | :--- |
| **`FleetRentalCoordinator`** | Orchestrates the reservation and read-only availability use cases: validates input/period, enforces no-past-date rule via `DateProvider`, invokes the selected `RentalPolicy`, checks conflicts via `RentalRepository`, saves confirmed rentals, and triggers `NotificationSender`. | Closed to modification when new tiers, storage backends, or notification channels are introduced. |
| **`RentalPolicy`** (interface) | Defines the behavioural contract for evaluating customer-tier limits (max days and max concurrent active rentals) without side effects. | Open to extension: new tiers implement `RentalPolicy` and are registered in the Composition Root map. |
| **`IndividualRentalPolicy`** | Enforces Individual Member rules (`maxConcurrentRentals = 1`, `maxRentalDays = 7`). | Independent module; changing Individual limits does not touch Corporate rules or the coordinator. |
| **`CorporateRentalPolicy`** | Enforces Corporate Account rules (`maxConcurrentRentals = 5`, `maxRentalDays = 30`). | Independent module; supports corporate-specific rule growth cleanly. |
| **`PolicyViolation`** | Immutable value object carrying a structured rejection `code` and human-readable `message`. | Eliminates raw ad-hoc error strings between policies and the coordinator. |
| **`RentalPeriod`** | Enforces half-open date interval `[start, end)` invariants (`start < end`), duration calculation, and overlap detection. | Stable value object; no subclassing needed. |
| **`RentalRepository`** | Encapsulates persistence, conflict lookup, customer active counts, and rental ID allocation. | Swappable between `InMemoryRentalRepository` (Fake/Sprint 1) and future SQL/Firestore implementations. |
| **`DateProvider`** | Supplies the current calendar date (`today()`). | Swappable between system clock in production and fixed Stub clock in tests. |
| **`NotificationSender`** | Sends a single confirmation payload after a reservation is saved. | Swappable between console/email/SMS adapters, Spy doubles, and Fault doubles. |

---

## 3. Over-Engineering Boundary: Where We Stopped Abstracting (Section 5.7)

Applying SOLID blindly can create unnecessary indirection ("interface explosion"). We intentionally **stopped abstracting** at four concrete boundaries:

1. **No Interface for `RentalPeriod`, `RentalRecord`, `RentalOutcome`, `AvailabilityResult`, or `PolicyViolation`:** These are pure, deterministic, immutable value objects and domain records with zero I/O or polymorphic variation. Wrapping them in interfaces (`IRentalPeriod`, `IRentalRecord`) would add boilerplate with zero maintainability gain.
2. **No Generic `RuleEngine<T>` or `AbstractPolicyFactory`:** With two tiers (`INDIVIDUAL`, `CORPORATE`) and a simple `Map<CustomerTier, RentalPolicy>` wired at startup, a dynamic rule engine or reflection-based plugin loader would violate YAGNI and obscure simple business rules.
3. **No Separate `ConflictDetector` Service Interface:** Half-open interval overlap (`a.start < b.end && b.start < a.end`) is a core mathematical domain invariant owned directly by `RentalPeriod` and queried through `RentalRepository.findConflict(...)`. Splitting it into a standalone strategy interface adds indirection for a rule that does not vary by customer or deployment.
4. **No Separate Read vs. Write Coordinator Split (CQRS) Yet:** `FleetRentalCoordinator` exposes only two use-case methods (`checkAvailability` and `reserveVehicle`) plus `getActiveRentalsSnapshot()`. Splitting it into separate `AvailabilityQueryService` and `ReservationCommandService` classes is deferred until read workloads or reporting requirements grow significantly in later milestones.

---

## 4. Behavioural Contracts & Liskov Substitution Principle (Sections 5.4–5.5)

### `RentalPolicy.validate(RentalPeriod period, long currentActiveRentals)` Contract

| Contract Element | Formal Specification |
| :--- | :--- |
| **Preconditions** | • `period != null` (already guaranteed valid `start < end` by `RentalPeriod.of(...)`).<br>• `currentActiveRentals >= 0`. |
| **Postconditions** | • Returns `Optional.empty()` **if and only if** `period.durationDays() <= maxRentalDays()` AND `currentActiveRentals < maxConcurrentRentals()`.<br>• Returns `Optional.of(PolicyViolation)` with a non-blank `code` (`DURATION_EXCEEDED` or `QUOTA_EXCEEDED`) and descriptive `message` when a tier rule is breached.<br>• **Never** returns `null` and **never** throws checked or unexpected runtime exceptions for valid inputs. |
| **Invariants** | • **Pure / Side-Effect Free:** Calling `validate(...)` must never mutate any repository, counter, or shared policy state.<br>• **Deterministic:** Given identical `(period, currentActiveRentals)`, repeated calls always return identical results.<br>• `maxConcurrentRentals() >= 1` and `maxRentalDays() >= 1`. |

### Concrete LSP Subtype Violation Example & Prevention

#### The Violation (`PromotionalCorporatePolicy` Breaking LSP)
Suppose a developer adds a subclass `PromotionalCorporatePolicy implements RentalPolicy` with two subtle defects:
1. **Strengthened Precondition:** It rejects any `period` whose `start` falls on a Friday or Saturday by throwing `new IllegalStateException("Weekend promo blocked")` instead of returning `Optional<PolicyViolation>`.
2. **Hidden State Mutation:** Inside `validate(...)`, it decrements a shared `private int remainingPromoSlots--` counter on every call—even if `FleetRentalCoordinator` later rejects the booking due to a `VEHICLE_CONFLICT`.

**Why This Breaks LSP:** `FleetRentalCoordinator` depends only on the `RentalPolicy` contract, expecting `validate(...)` to be pure and to report rejections exclusively via `Optional<PolicyViolation>`. Substituting `PromotionalCorporatePolicy` causes unhandled crashes on weekend requests and silently burns promo slots on rejected bookings, violating state invariance.

#### How Our Contract Prevents It
* **Explicit Non-Throwing Outcome Contract:** All domain rejections must be returned as `Optional<PolicyViolation>` rather than thrown as exceptions; any subtype throwing an exception for valid inputs immediately fails the shared `RentalPolicy` contract test suite.
* **Stateless Policy Design (`final`, no mutable fields):** Concrete policies hold only `private final` rule constants (`maxConcurrentRentals`, `maxRentalDays`) and receive `currentActiveRentals` as an input parameter rather than mutating internal counters.
* **Uniform Contract Verification:** Every `RentalPolicy` implementation registered in the Composition Root is verified against the same boundary contract checks (`duration == max`, `duration == max + 1`, `active == max - 1`, `active == max`, and zero side effects on repeated invocations).
