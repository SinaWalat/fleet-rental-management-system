# ADR-001: Adoption of Four-Layer Package Architecture with Dependency Inversion

* **Status:** Accepted
* **Date:** 2026-12-11
* **Deciders:** Sina Walat & Elaf Mustafa (Fleet Rental Management System Team)
* **Milestone Alignment:** Milestone 3 (Sprint 2 — Chapter 10, Template C.5)

---

## 1. Context
In Milestone 1 and Milestone 2, all Java 17 classes lived inside a single flat package (`com.fleetrental`). While Milestone 2 successfully extracted SOLID interfaces (`RentalRepository`, `DateProvider`, `NotificationSender`, `RentalPolicy`), keeping domain logic, use-case coordination, legacy adapters (`LegacyDriverDirectoryAdapter`), notification decorators (`AuditLoggingNotificationDecorator`), and the composition root in one flat directory created two growing risks in Sprint 2:
1. **Unchecked Coupling Risk:** Any domain class could accidentally import concrete legacy classes (`LegacyLicenseService`, `LegacyServiceException`) or storage classes (`InMemoryRentalRepository`) without compiler or CI warnings.
2. **Low Navigability & Unclear Ownership:** As the codebase grew beyond 25 classes with Adapter, Decorator, Strategy, and State patterns, developers could not tell at a glance which types were pure business rules versus swappable technical adapters.

---

## 2. Decision
We partition the codebase into **four explicit Java packages** governed by a strict **4×4 Permitted-Dependency Matrix** and **Dependency Inversion (DIP)**:
1. **`com.fleetrental.domain`:** Owns Entities (`RentalRecord`, `RentalLifecycle`), Value Objects (`RentalPeriod`, `RentalOutcome`, `DriverVerificationResult`, etc.), Strategy/State rules (`RentalPolicy`, `RentalState`), and **all port interfaces** (`RentalRepository`, `DateProvider`, `NotificationSender`, `DriverDirectory`). Depends on **nothing** outside the Java standard library.
2. **`com.fleetrental.application`:** Owns use-case orchestration (`FleetRentalCoordinator`). Depends **only** on `domain`.
3. **`com.fleetrental.infrastructure`:** Owns concrete technical adapters (`InMemoryRentalRepository`, `SystemDateProvider`, `AuditLogNotificationSender`, `AuditLoggingNotificationDecorator`, `LegacyDriverDirectoryAdapter`, `LegacyLicenseService`). Depends **only** on `domain` ports (inverting traditional top-down layering).
4. **`com.fleetrental.ui`:** Owns `FleetRentalConsoleView` and `FleetRentalCompositionRoot` (the sole wiring point permitted to instantiate `infrastructure` classes and inject them into `application`).

We further enforce these package rules automatically inside **`scripts/check.sh`** on every GitHub Actions CI run.

---

## 3. Alternatives Considered

| Alternative | Description | Why Rejected |
| :--- | :--- | :--- |
| **Option A: Keep Flat Single Package (`com.fleetrental`)** | Leave all ~30 classes in one package and rely on developer discipline during PR reviews. | Zero structural boundary; easy for `LegacyServiceException` or `InMemoryRentalRepository` to leak into domain logic unnoticed. |
| **Option B: Classic Top-Down 3-Layer (No DIP)** | `ui → domain → infrastructure`, where domain directly calls concrete storage and legacy services. | Couples business rules to technical volatility; violates SDP/DIP and breaks fast deterministic unit testing with Stubs/Fakes/Spies. |
| **Option C: Multi-Module Maven/Gradle Hexagonal Build with Spring DI** | Separate build artifacts per layer with annotation-based Spring dependency injection. | Over-engineered for a 2-person academic sprint; adds heavy build/framework complexity when plain Java 17 packages + `FleetRentalCompositionRoot` + `scripts/check.sh` achieve identical dependency enforcement. |

---

## 4. Consequences

### Benefits
* **Guaranteed Domain Isolation:** `domain` remains 100% pure Java with Instability $I = 0$, allowing all 19 AAA tests (`TC-01`–`TC-19`) to execute in milliseconds without external services.
* **Plug-and-Play Infrastructure:** Replacing `InMemoryRentalRepository` with PostgreSQL or swapping `LegacyLicenseService` requires editing only `infrastructure` and `FleetRentalCompositionRoot`—zero edits in `domain` or `application`.
* **Machine-Enforced Architecture:** Forbidden cross-layer imports fail CI automatically instead of relying on manual human memory.

### Costs & Trade-Offs
* **Public Visibility Across Packages:** Domain types and constructors used by `application` and `infrastructure` must be `public` rather than package-private (while `RentalLifecycle.transitionTo(...)` stays package-private inside `domain` so external packages still cannot bypass State rules).
* **Slightly More Boilerplate Imports:** Developers must manage explicit cross-package imports and keep wiring strictly inside `FleetRentalCompositionRoot`.

---

## 5. Verification
This architectural decision is continuously verified by three automated checks in `scripts/check.sh` (executed by GitHub Actions on every PR):
1. **Forbidden-Import Scan:** Fails the build if `domain` imports `ui`/`application`/`infrastructure`, if `application` imports `ui`/`infrastructure`, or if `infrastructure` imports `ui`/`application`.
2. **Java 17 Full Layered Compilation:** Compiles all four packages (`domain`, `application`, `infrastructure`, `ui`) cleanly with zero errors.
3. **19-Case AAA Regression Suite (`TC-01`–`TC-19`):** Runs both Milestone 2 SOLID checks (`FleetRentalChecks`) and Milestone 3 Pattern checks (`PatternChecks`) against the layered packages.
