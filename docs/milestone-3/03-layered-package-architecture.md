# Deliverable 3.3: Four-Layer Package Architecture & Permitted-Dependency Matrix

## 1. Four-Layer Package Allocation & UML Dependency Diagram (Sections 10.1–10.3)

All system classes and interfaces are organised under four explicit Java 17 packages beneath `com.fleetrental`:

* **`com.fleetrental.domain` (Core Business Rules & Ports — Zero External Dependencies):**
  * *Entities:* `RentalRecord`, `RentalLifecycle`
  * *Value Objects:* `RentalPeriod`, `CustomerTier`, `RentalStatus`, `PolicyViolation`, `AvailabilityResult`, `RentalOutcome`, `DriverVerificationResult`, `StateTransitionResult`
  * *Strategy & State Rules:* `RentalPolicy`, `IndividualRentalPolicy`, `CorporateRentalPolicy`, `RentalState`, `RequestedState`, `ConfirmedState`, `ActiveState`, `CompletedState`, `CancelledState`
  * *Domain-Owned Ports & Exceptions:* `RentalRepository`, `DateProvider`, `NotificationSender`, `NotificationDeliveryException`, `DriverDirectory`
* **`com.fleetrental.application` (Use-Case Orchestration):**
  * `FleetRentalCoordinator`
* **`com.fleetrental.infrastructure` (External Adapters, Storage & Technical Details — Depends on `domain` via DIP):**
  * `InMemoryRentalRepository`, `SystemDateProvider`, `AuditLogNotificationSender`, `AuditLoggingNotificationDecorator`, `LegacyLicenseService`, `LegacyServiceException`, `LegacyDriverDirectoryAdapter`
* **`com.fleetrental.ui` (Entry Point, Composition Root & Dispatch Console Views):**
  * `FleetRentalCompositionRoot`, `FleetRentalConsoleView`

### UML Package Dependency Diagram

```mermaid
flowchart TB
    subgraph UI["com.fleetrental.ui"]
        CR["FleetRentalCompositionRoot"]
        CV["FleetRentalConsoleView"]
    end

    subgraph APP["com.fleetrental.application"]
        COORD["FleetRentalCoordinator"]
    end

    subgraph INFRA["com.fleetrental.infrastructure"]
        MEM["InMemoryRentalRepository"]
        CLK["SystemDateProvider"]
        AUD["AuditLogNotificationSender"]
        DEC["AuditLoggingNotificationDecorator"]
        LEG["LegacyLicenseService / LegacyServiceException"]
        ADP["LegacyDriverDirectoryAdapter"]
    end

    subgraph DOM["com.fleetrental.domain (Zero Outward Dependencies)"]
        ENT["Entities: RentalRecord, RentalLifecycle"]
        VO["Value Objects: RentalPeriod, CustomerTier, RentalStatus,\nAvailabilityResult, RentalOutcome, PolicyViolation,\nDriverVerificationResult, StateTransitionResult"]
        PAT["Strategy & State: RentalPolicy (Individual/Corporate),\nRentalState (Requested/Confirmed/Active/Completed/Cancelled)"]
        PORTS["Ports: RentalRepository, DateProvider,\nNotificationSender (+ NotificationDeliveryException), DriverDirectory"]
    end

    UI -->|"invokes use cases"| APP
    UI -->|"reads DTOs/outcomes"| DOM
    CR -->|"wires concrete adapters (DI only)"| INFRA
    APP -->|"enforces rules & calls ports"| DOM
    INFRA -->|"implements domain ports (DIP)"| DOM
```

---

## 2. 4×4 Permitted-Dependency Matrix & Automated Check (Sections 10.4–10.5)

### Permitted-Dependency Matrix (Row Imports From Column)

| Importing Package \ Target Package | `ui` | `application` | `domain` | `infrastructure` |
| :--- | :---: | :---: | :---: | :---: |
| **`com.fleetrental.ui`** | — | **Allowed** | **Allowed** *(value objects & outcomes)* | **Allowed** *(`FleetRentalCompositionRoot` wiring only)* |
| **`com.fleetrental.application`** | **FORBIDDEN** | — | **Allowed** | **FORBIDDEN** |
| **`com.fleetrental.domain`** | **FORBIDDEN** | **FORBIDDEN** | — | **FORBIDDEN** |
| **`com.fleetrental.infrastructure`** | **FORBIDDEN** | **FORBIDDEN** | **Allowed** *(Dependency Inversion)* | **—** |

### Automated Forbidden-Import Gate (`scripts/check.sh`)
To prevent accidental architectural erosion, `scripts/check.sh` runs an automated static import scan in GitHub Actions on every Pull Request and fails the build (exit code `1`) if any of the following rules are violated:
1. Any file in `src/main/java/com/fleetrental/domain/` contains `import com.fleetrental.(ui|application|infrastructure)`.
2. Any file in `src/main/java/com/fleetrental/application/` contains `import com.fleetrental.(ui|infrastructure)`.
3. Any file in `src/main/java/com/fleetrental/infrastructure/` contains `import com.fleetrental.(ui|application)`.
4. Any presentation view in `src/main/java/com/fleetrental/ui/` (excluding `FleetRentalCompositionRoot.java`) contains `import com.fleetrental.infrastructure`.

---

## 3. Package Cohesion & Coupling Principles Justification

### Cohesion Principles (What Belongs Together)
* **REP (Reuse/Release Equivalence Principle):** `com.fleetrental.domain` forms a self-contained, reusable business kernel with zero third-party or infrastructure dependencies; it can be tested and released independently of storage or UI choices.
* **CCP (Common Closure Principle):** Classes that change for the same reason live together—changing corporate rental caps or lifecycle states modifies only `domain`, whereas replacing the in-memory repository with PostgreSQL or switching the legacy license provider modifies only `infrastructure`.
* **CRP (Common Reuse Principle):** Consumers of `domain` (such as `application` or tests) are never forced to depend on unused legacy license exceptions, console formatting, or storage implementations because those live in `infrastructure` and `ui`.

### Coupling Principles (How Packages Depend on Each Other)
* **ADP (Acyclic Dependencies Principle):** The package dependency graph is strictly a Directed Acyclic Graph (DAG): `ui → {application, infrastructure, domain}`, `application → domain`, and `infrastructure → domain`. Zero cyclic dependencies exist.
* **SDP (Stable Dependencies Principle):** Volatile layers (`ui`, `infrastructure`, `application`) depend strictly in the direction of stability toward `domain`, which has zero outgoing package dependencies (Instability $I = \frac{C_e}{C_a + C_e} = \frac{0}{3 + 0} = 0.0$).
* **SAP (Stable Abstractions Principle):** Because `domain` is maximally stable ($I = 0$), it exposes stable abstractions (`RentalRepository`, `DateProvider`, `NotificationSender`, `DriverDirectory`, `RentalPolicy`, `RentalState`) so concrete implementations in `infrastructure` can evolve without forcing changes in `domain` or `application`.

---

## 4. Entities, Value Objects & Domain-Owned Repository Contract (Sections 10.6–10.7)

### Entity vs. Value Object Classification

| Domain Type | Classification | Identity / Equality Basis | Mutability & Invariants |
| :--- | :---: | :--- | :--- |
| **`RentalRecord`** | **Entity** | Unique `rentalId` (e.g., `RNT-0001`). Two records with identical dates/vehicles but different IDs are distinct bookings. | Immutable fields once created; owns a valid `RentalPeriod`. |
| **`RentalLifecycle`** | **Entity** | Unique `rentalId`. Tracks state progression across time (`REQUESTED → CONFIRMED → ACTIVE → COMPLETED/CANCELLED`). | Controlled state transitions only; no public `setStatus(...)`. |
| **`RentalPeriod`** | **Value Object** | Value equality on `(start, end)`. | Strictly immutable; enforces `start < end` and half-open `[start, end)` overlap math. |
| **`CustomerTier` & `RentalStatus`** | **Value Object (Enum)** | Closed constant values (`INDIVIDUAL`, `CORPORATE`; 5 lifecycle statuses). | Immutable compile-time constants. |
| **`PolicyViolation`** | **Value Object** | Value equality on `(code, message)`. | Immutable rule-violation payload returned by `RentalPolicy`. |
| **`AvailabilityResult` & `RentalOutcome`** | **Value Object** | Structured return payload values (`status`/`confirmed`, `code`, `message`). | Immutable query/command results replacing console I/O. |
| **`DriverVerificationResult` & `StateTransitionResult`** | **Value Object** | Structured verification/transition status, code, and message. | Immutable fail-closed boundary outputs. |

### Domain-Owned `RentalRepository` Storage Contract (`com.fleetrental.domain`)
The `RentalRepository` interface is owned by **`com.fleetrental.domain`** (never by `infrastructure`) so domain and application code dictate persistence needs via Dependency Inversion:
* `Optional<RentalRecord> findConflict(String vehicleId, RentalPeriod period)` — returns the first overlapping booking on `vehicleId` using half-open `[start, end)` rules; read-only.
* `long countActiveByCustomer(String customerId)` — counts active bookings for quota checks; read-only.
* `String nextRentalId()` — allocates the next sequential booking identifier (`RNT-0001`, ...).
* `void save(RentalRecord record)` — persists a newly confirmed `RentalRecord`.
* `List<RentalRecord> findAllSnapshot()` — returns an unmodifiable defensive copy of stored records (preventing collection leaks).
