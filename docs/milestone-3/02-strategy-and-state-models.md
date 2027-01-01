# Deliverable 3.2: Behavioural Pattern Models — Strategy vs. State Lifecycle

## 1. Variation Pressure Analysis: Strategy vs. State (Sections 9.1–9.3 & 9.7)

| Dimension | Strategy Pattern (`RentalPolicy`) | State Pattern (`RentalState`) |
| :--- | :--- | :--- |
| **Source of Variation** | Business rules vary by **customer classification** (`INDIVIDUAL` vs. `CORPORATE`). | Legal operations and behaviour vary by **booking lifecycle stage** over time. |
| **Who Chooses the Variant?** | External caller / `FleetRentalCompositionRoot` selects the policy from a `Map<CustomerTier, RentalPolicy>`. | The booking context (`RentalLifecycle`) transitions itself from one state to the next on domain commands. |
| **Self-Transitioning?** | **No.** An `IndividualRentalPolicy` never turns itself into a `CorporateRentalPolicy`. | **Yes.** `RequestedState` transitions to `ConfirmedState` → `ActiveState` → `CompletedState` (or `CancelledState`). |
| **Conditional Cascade Replaced** | Replaces `if (tier == INDIVIDUAL) ... else if (tier == CORPORATE)` validation branches. | Replaces scattered `if (status == CONFIRMED && ...)` lifecycle guards and eliminates unsafe `setStatus(...)` mutations. |

---

## 2. Complete State Transition Table & UML Diagram (Section 9.3)

We model the reservation lifecycle across **5 explicit states**: `REQUESTED`, `CONFIRMED`, `ACTIVE` (Checked-Out), `COMPLETED` (terminal), and `CANCELLED` (terminal).

### State Invariants Enforced
1. **No unrestricted public `setStatus(...)` setter exists:** Callers may only invoke domain operations (`confirm()`, `checkOut()`, `complete()`, `cancel()`).
2. **State Invariance on Rejection:** Every rejected operation returns a failed `StateTransitionResult` and leaves `currentState` **completely unchanged**.
3. **Terminal-State Immutability:** `COMPLETED` and `CANCELLED` reject every further lifecycle operation.

### Complete State Transition Table (5 States × 4 Operations)

| Current State | `confirm()` | `checkOut()` | `complete()` | `cancel()` |
| :--- | :--- | :--- | :--- | :--- |
| **`REQUESTED`** | **Allowed → `CONFIRMED`** | Rejected (`ILLEGAL_TRANSITION`) — stays `REQUESTED` | Rejected (`ILLEGAL_TRANSITION`) — stays `REQUESTED` | **Allowed → `CANCELLED`** |
| **`CONFIRMED`** | Rejected (`ALREADY_CONFIRMED`) — stays `CONFIRMED` | **Allowed → `ACTIVE`** | Rejected (`ILLEGAL_TRANSITION`) — stays `CONFIRMED` | **Allowed → `CANCELLED`** |
| **`ACTIVE`** | Rejected (`ILLEGAL_TRANSITION`) — stays `ACTIVE` | Rejected (`ALREADY_ACTIVE`) — stays `ACTIVE` | **Allowed → `COMPLETED`** | Rejected (`CANNOT_CANCEL_ACTIVE`) — stays `ACTIVE` |
| **`COMPLETED`** *(Terminal)* | Rejected (`TERMINAL_STATE`) — stays `COMPLETED` | Rejected (`TERMINAL_STATE`) — stays `COMPLETED` | Rejected (`TERMINAL_STATE`) — stays `COMPLETED` | Rejected (`TERMINAL_STATE`) — stays `COMPLETED` |
| **`CANCELLED`** *(Terminal)* | Rejected (`TERMINAL_STATE`) — stays `CANCELLED` | Rejected (`TERMINAL_STATE`) — stays `CANCELLED` | Rejected (`TERMINAL_STATE`) — stays `CANCELLED` | Rejected (`TERMINAL_STATE`) — stays `CANCELLED` |

### UML Class Diagram (State Pattern)

```mermaid
classDiagram
    class RentalLifecycle {
        -String rentalId
        -RentalState currentState
        +getStatus() RentalStatus
        +confirm() StateTransitionResult
        +checkOut() StateTransitionResult
        +complete() StateTransitionResult
        +cancel() StateTransitionResult
        ~transitionTo(next: RentalState) void
    }

    class RentalState {
        <<interface>>
        +status() RentalStatus
        +confirm(ctx: RentalLifecycle) StateTransitionResult
        +checkOut(ctx: RentalLifecycle) StateTransitionResult
        +complete(ctx: RentalLifecycle) StateTransitionResult
        +cancel(ctx: RentalLifecycle) StateTransitionResult
    }

    class RequestedState
    class ConfirmedState
    class ActiveState
    class CompletedState
    class CancelledState

    RentalLifecycle o-- "1" RentalState : delegates to
    RequestedState ..|> RentalState
    ConfirmedState ..|> RentalState
    ActiveState ..|> RentalState
    CompletedState ..|> RentalState
    CancelledState ..|> RentalState
```

---

## 3. AAA Test Case Specifications for Patterns (State, Adapter & Decorator)

| Test ID | Pattern & Focus | Arrange (Given) | Act (When) | Assert (Then & State Invariance) |
| :--- | :--- | :--- | :--- | :--- |
| **TC-13** | State: Happy-Path Lifecycle | New `RentalLifecycle("RNT-0001")` in `REQUESTED`. | Call `confirm()`, then `checkOut()`, then `complete()`. | Transitions cleanly `REQUESTED → CONFIRMED → ACTIVE → COMPLETED`; all 3 return accepted. |
| **TC-14** | State: Permitted Cancellations | Two lifecycles: one in `REQUESTED`, one in `CONFIRMED`. | Call `cancel()` on both. | Both transition to `CANCELLED`. |
| **TC-15** | State: Illegal State Jumps | Lifecycles in `REQUESTED`, `CONFIRMED`, and `ACTIVE`. | `REQUESTED.checkOut()`, `REQUESTED.complete()`, `CONFIRMED.complete()`, `ACTIVE.cancel()`. | All 4 return rejected (`ILLEGAL_TRANSITION` / `CANNOT_CANCEL_ACTIVE`); every lifecycle's status remains unchanged. |
| **TC-16** | State: Terminal Immutability | One `COMPLETED` lifecycle and one `CANCELLED` lifecycle. | Invoke `confirm()`, `checkOut()`, `complete()`, and `cancel()` on both. | All 8 calls rejected with `TERMINAL_STATE`; statuses remain `COMPLETED` and `CANCELLED`. |
| **TC-17** | Adapter: Valid & Unknown | Stub `LegacyLicenseService` returning `"ACTIVE\|CORP"` and `"NOT_FOUND"`. | Call `adapter.lookupDriver("CORP-01")` and `adapter.lookupDriver("GHOST-99")`. | Returns `VERIFIED (CORPORATE)` and `NOT_FOUND` respectively; booking for `"GHOST-99"` rejected (`DRIVER_NOT_FOUND`). |
| **TC-18** | Adapter: Corrupted & Outage | Stub returning `"ACTIVE\|VIP99"` and Fault throwing `LegacyServiceException`. | Call `adapter.lookupDriver(...)` for both. | Translates to `CORRUPTED_DATA` and `SERVICE_UNAVAILABLE` without crashing or silently defaulting to `INDIVIDUAL`. |
| **TC-19** | Decorator: Execution Order | `AuditLoggingNotificationDecorator` wrapping Spy (success) and Fault (failure). | Invoke `sendConfirmation(record)` on both. | Success logs `"AUDIT:DELIVERED:..."` after delegate runs; failure logs `"AUDIT:FAILED:..."` and rethrows `NotificationDeliveryException`. |

---

## 4. Observer & Command Working-Knowledge Evaluation (Sections 9.4–9.5)

* **Where Observer Fits (`BookingEventPublisher`):** After `RentalRepository.save(record)` commits a confirmed reservation, multiple independent subscribers (Email Confirmation, SMS Dispatch Alert, Fleet Utilisation Metrics) could subscribe to a `BookingConfirmedEvent` instead of expanding `FleetRentalCoordinator` with more constructor ports.
  * **Partial-Failure Risk:** If Subscriber #2 throws a runtime or I/O exception after Subscriber #1 succeeded and after the reservation is persisted, naive synchronous notification aborts Subscriber #3 and misleads the caller into thinking the booking failed. Mitigation requires per-subscriber try/catch isolation and recording failed deliveries for asynchronous replay.
* **Where Command Fits (`ReserveVehicleCommand`):** In a batch-import or offline-mobile dispatch queue, wrapping a booking request as a Command object decouples request creation from execution.
  * **Stale-Command Risk:** A command validated when queued at 09:00 can become stale by 09:05 if another officer books the same vehicle or exhausts the customer's quota. Therefore, every Command must re-run conflict and policy checks inside `execute()` against live repository state rather than trusting pre-queued validation flags.
