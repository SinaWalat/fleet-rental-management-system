# Deliverable 3.1: Creational & Structural Pattern Models — Adapter, Decorator & Declined Patterns

## 1. Legacy Driver License Directory Adapter Model (Section 8.5)

Before reserving a vehicle, the Fleet Rental domain verifies a customer's license status and tier through an external **Legacy Driver License Verification Service** (`LegacyLicenseService`). Because that legacy system returns raw pipe-delimited string records (e.g., `"ACTIVE|IND"`, `"NOT_FOUND"`) and throws provider-specific timeout errors, we isolate it behind a domain-owned port (`DriverDirectory`) and a concrete **Object Adapter** (`LegacyDriverDirectoryAdapter`).

### UML Class Diagram (Adapter Pattern)

```mermaid
classDiagram
    class FleetRentalCoordinator {
        -DriverDirectory driverDirectory
        +reserveVehicle(...) RentalOutcome
    }

    class DriverDirectory {
        <<interface>>
        +lookupDriver(customerId: String) DriverVerificationResult
    }

    class DriverVerificationResult {
        -Status status
        -CustomerTier verifiedTier
        -String reason
        +verified(tier: CustomerTier)$ DriverVerificationResult
        +notFound(customerId: String)$ DriverVerificationResult
        +corrupted(rawPayload: String)$ DriverVerificationResult
        +unavailable(detail: String)$ DriverVerificationResult
    }

    class LegacyDriverDirectoryAdapter {
        -LegacyLicenseService legacyService
        +lookupDriver(customerId: String) DriverVerificationResult
    }

    class LegacyLicenseService {
        <<external provider>>
        +fetchRawDriverRecord(driverId: String) String
    }

    FleetRentalCoordinator --> DriverDirectory : depends on port
    DriverDirectory ..> DriverVerificationResult : returns
    LegacyDriverDirectoryAdapter ..|> DriverDirectory : implements
    LegacyDriverDirectoryAdapter --> LegacyLicenseService : adapts
```

### Adapter Translation & Failure Contract Table

| Scenario | Raw Legacy Provider Output / Fault | Adapter Translation (`DriverVerificationResult`) | Coordinator Booking Behaviour & Invariant |
| :--- | :--- | :--- | :--- |
| **1. Valid Category Codes** | `"ACTIVE\|IND"` or `"ACTIVE\|CORP"` | `VERIFIED` with `CustomerTier.INDIVIDUAL` or `CustomerTier.CORPORATE` | Proceeds to policy and conflict checks using the verified tier. |
| **2. Unknown Actor Record** | `"NOT_FOUND"`, `null`, or blank string `""` | `NOT_FOUND` (`verifiedTier == null`) | Rejects booking with `DRIVER_NOT_FOUND`; repository untouched; zero notifications sent. |
| **3. Unrecognised / Corrupted Code** | `"ACTIVE\|VIP99"`, `"SUSPENDED\|IND"`, or missing `"\|"` delimiter | `CORRUPTED_DATA` (`verifiedTier == null`, raw code quarantined) | Rejects booking fail-closed with `INVALID_DRIVER_RECORD`; **never** silently defaults to `INDIVIDUAL`. |
| **4. External Provider Outage / Timeout** | Throws `LegacyServiceException` (e.g., `"Legacy license gateway timeout"`) | Catches provider exception and translates to `SERVICE_UNAVAILABLE` | Rejects booking fail-closed with `DIRECTORY_UNAVAILABLE`; repository untouched; **no** unchecked crash or hidden retry loop. |

---

## 2. Selected Chapter 8 Pattern: Decorator (`AuditLoggingNotificationDecorator`)

### Justification (Section 8.7)
Milestone 2 defined a single-method `NotificationSender` interface. In Sprint 2, dispatch operations require a persistent compliance audit trail recording both **successful deliveries** and **failed delivery attempts** without editing existing senders (`AuditLogNotificationSender` or future SMTP/SMS adapters) and without adding logging code inside `FleetRentalCoordinator`.

A **Decorator** (`AuditLoggingNotificationDecorator`) implements `NotificationSender` and wraps any inner `NotificationSender` transparently:

```mermaid
classDiagram
    class NotificationSender {
        <<interface>>
        +sendConfirmation(record: RentalRecord) void
    }
    class AuditLogNotificationSender {
        +sendConfirmation(record: RentalRecord) void
    }
    class AuditLoggingNotificationDecorator {
        -NotificationSender delegate
        -List~String~ auditEntries
        +sendConfirmation(record: RentalRecord) void
        +getAuditEntriesSnapshot() List~String~
    }
    AuditLogNotificationSender ..|> NotificationSender
    AuditLoggingNotificationDecorator ..|> NotificationSender
    AuditLoggingNotificationDecorator --> NotificationSender : wraps delegate
```

### Explicit Wrapper Execution Order
1. `FleetRentalCoordinator` calls `AuditLoggingNotificationDecorator.sendConfirmation(record)`.
2. The decorator calls **`delegate.sendConfirmation(record)` first** (never logs success prematurely).
3. **On delegate success:** Decorator appends `"AUDIT:DELIVERED:" + rentalId + ":" + vehicleId` to `auditEntries` and returns normally.
4. **On delegate failure (`NotificationDeliveryException`):** Decorator appends `"AUDIT:FAILED:" + rentalId + ":" + ex.getMessage()` and **rethrows the exact `NotificationDeliveryException`** so the coordinator's Milestone 2 partial-failure policy (`CONFIRMED_NOTIFICATION_FAILED`) executes without alteration.

---

## 3. Declined Chapter 8 Pattern Justification

* **Declined Pattern:** **Abstract Factory** (and external Dependency Injection / IoC containers).
* **Why Declined:** Our application currently wires a single coherent object family (`RentalRepository`, `DateProvider`, `DriverDirectory`, `NotificationSender`, and two `RentalPolicy` instances) once at startup inside `FleetRentalCompositionRoot`. Introducing an `AbstractFleetInfrastructureFactory` hierarchy with multiple concrete factory classes would add indirection and boilerplate without any runtime requirement to switch entire infrastructure families dynamically. Plain constructor injection in `FleetRentalCompositionRoot` achieves full Dependency Inversion with zero unnecessary abstractions.
