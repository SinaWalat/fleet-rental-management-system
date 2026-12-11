# Deliverable 2.2: Interface Segregation, Dependency Inversion & Composition Root

## 1. Client-Owned Narrow Interfaces (ISP & DIP, Sections 6.1–6.4)

To apply the **Dependency Inversion Principle (DIP)** and **Interface Segregation Principle (ISP)**, `FleetRentalCoordinator` (the high-level policy module) owns three small, purpose-built interfaces and never depends directly on concrete databases, system clocks, or outbound messaging SDKs.

| Boundary | Narrow Interface | Exact Methods | Why It Belongs to the Client (`FleetRentalCoordinator`) |
| :--- | :--- | :--- | :--- |
| **1. Notification / Audit Output** | `NotificationSender` | `void sendConfirmation(RentalRecord record) throws NotificationDeliveryException;` | The coordinator only needs to dispatch a single booking confirmation after saving a rental. It knows nothing about SMTP, SMS gateways, JSON formatting, or retry queues. |
| **2. Time Source** | `DateProvider` | `LocalDate today();` | Because Milestone 1 Decision Note 2 uses date-only intervals `[start, end)`, the coordinator only needs the current calendar date (`LocalDate`), not timezone IDs, millisecond instants, or scheduling timers. |
| **3. State Storage** | `RentalRepository` | • `Optional<RentalRecord> findConflict(String vehicleId, RentalPeriod period)`<br>• `long countActiveByCustomer(String customerId)`<br>• `String nextRentalId()`<br>• `void save(RentalRecord record)`<br>• `List<RentalRecord> findAllSnapshot()` | Exposes only the exact five domain queries/commands required by Sprint 1 MVP stories (`US-02` and `US-01`)—hiding underlying `ArrayList` or SQL mechanics behind an unmodifiable snapshot contract. |

---

## 2. Narrow Interfaces vs. Over-Wide "Fat Interface" (ISP Contrast)

### Anti-Pattern: The "Fat Interface" (`FleetPlatformGateway`)
```java
// BAD: Violates ISP — forces FleetRentalCoordinator to depend on methods it never calls
public interface FleetPlatformGateway {
    void saveRental(RentalRecord record);
    void deleteRental(String rentalId);
    void exportMonthlyCsvReport(int year, int month);
    void chargeCreditCard(String customerId, double amount);
    void sendEmail(String to, String subject, String body);
    void sendSms(String phone, String text);
    void pingVehicleGps(String vehicleId);
    LocalDate getCurrentDate();
}
```

### Why Narrow Interfaces Beat the Fat Interface
* **Eliminates Forced Recompilation & Coupling:** If billing (`chargeCreditCard`) or GPS telemetry (`pingVehicleGps`) changes, `FleetRentalCoordinator` is completely unaffected because it never imports or references those methods.
* **Prevents Dummy/Unsupported Stubs in Tests:** Testing `FleetRentalCoordinator` against a fat interface forces every test double to implement 8+ unrelated methods (often throwing `UnsupportedOperationException`). With narrow single-method interfaces like `DateProvider` and `NotificationSender`, a Stub or Spy is a one-line lambda or tiny focused class.
* **Protects Read-Only Boundaries:** Future read-only consumers (such as a dashboard or availability service) only need conflict/snapshot queries and never gain accidental access to destructive operations like `deleteRental` or billing calls.

---

## 3. Notification Partial-Failure Policy (Section 6.3)

Because sending an email/SMS crosses an unreliable I/O boundary *after* a reservation passes all domain invariants, the system enforces an explicit **Persist-First, Single-Attempt Notification Policy**:

1. **Booking Remains Stored (No Rollback):** `repository.save(record)` executes **before** `notificationSender.sendConfirmation(record)`. Once a vehicle is validly reserved and persisted, a downstream email/SMS outage does **not** roll back or delete the customer's reservation.
2. **Single Attempt Without Hidden Retries:** `FleetRentalCoordinator` invokes `notificationSender.sendConfirmation(record)` **exactly once**. Hidden retry loops or `Thread.sleep(...)` backoffs inside domain logic are forbidden because they block dispatch officers, risk duplicate notifications, and make deterministic testing impossible.
3. **Explicit Partial-Failure Outcome Returned:** If `NotificationSender` throws the declared `NotificationDeliveryException`, the coordinator catches it cleanly and returns `RentalOutcome.confirmedWithNotificationWarning(record, ex.getMessage())`:
   * `isConfirmed()` → **`true`** (the reservation succeeded and is stored).
   * `isNotificationSent()` → **`false`** (alerts the caller that delivery failed).
   * `getCode()` → **`"CONFIRMED_NOTIFICATION_FAILED"`**.
   * `getRentalRecord()` → returns the saved `RentalRecord` (so the dispatch officer can read the Rental ID and notify the customer manually).
4. **Zero Notifications on Rejected Bookings:** If input validation, past-date check, policy validation, or conflict detection fails, `notificationSender.sendConfirmation(...)` is invoked **0 times**.

---

## 4. Composition Root Specification (Section 6.5)

All concrete collaborators (`InMemoryRentalRepository`, `IndividualRentalPolicy`, `CorporateRentalPolicy`, `SystemDateProvider`, `AuditLogNotificationSender`) are instantiated and wired together via **constructor injection** in a single dedicated entry point: `FleetRentalCompositionRoot`. Domain classes never call `new` on external collaborators.

### Composition Root Object / Wiring Diagram

```mermaid
flowchart TB
    CR["FleetRentalCompositionRoot<br/>(Single Wiring Point)"]

    REPO["InMemoryRentalRepository<br/>«implements RentalRepository»"]
    CLK["SystemDateProvider<br/>«implements DateProvider»"]
    NOTIF["AuditLogNotificationSender<br/>«implements NotificationSender»"]

    PMAP["Map&lt;CustomerTier, RentalPolicy&gt;"]
    IND["IndividualRentalPolicy<br/>(max 1 active, 7 days)"]
    CORP["CorporateRentalPolicy<br/>(max 5 active, 30 days)"]

    COORD["FleetRentalCoordinator<br/>(Constructor-Injected MVP)"]

    CR -->|instantiates| REPO
    CR -->|instantiates| CLK
    CR -->|instantiates| NOTIF
    CR -->|assembles| PMAP
    PMAP -->|INDIVIDUAL| IND
    PMAP -->|CORPORATE| CORP

    REPO -.->|injected as RentalRepository| COORD
    CLK -.->|injected as DateProvider| COORD
    NOTIF -.->|injected as NotificationSender| COORD
    PMAP -.->|injected as Map| COORD
```

### Composition Root Listing (`FleetRentalCompositionRoot.java`)

```java
package com.fleetrental;

import java.util.EnumMap;
import java.util.Map;

public final class FleetRentalCompositionRoot {
    private FleetRentalCompositionRoot() {
    }

    public static FleetRentalCoordinator createDefault() {
        RentalRepository repository = new InMemoryRentalRepository();
        DateProvider dateProvider = new SystemDateProvider();
        NotificationSender notificationSender = new AuditLogNotificationSender();
        return createWith(repository, dateProvider, notificationSender);
    }

    public static FleetRentalCoordinator createWith(
        RentalRepository repository,
        DateProvider dateProvider,
        NotificationSender notificationSender
    ) {
        Map<CustomerTier, RentalPolicy> policies = new EnumMap<>(CustomerTier.class);
        policies.put(CustomerTier.INDIVIDUAL, new IndividualRentalPolicy());
        policies.put(CustomerTier.CORPORATE, new CorporateRentalPolicy());
        return new FleetRentalCoordinator(repository, policies, dateProvider, notificationSender);
    }
}
```
