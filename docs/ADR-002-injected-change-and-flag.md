# ADR-002: Isolating CR-01 Insurance Waiver Verification Behind a Dedicated Gate, Port & Feature Flag

* **Status:** Accepted
* **Date:** 2026-12-12
* **Deciders:** Sina Walat & Elaf Mustafa (Fleet Rental Management System Team)
* **Milestone Alignment:** Milestone 4 (Sprint 3 — Chapters 12–13, Template C.5)

---

## 1. Context
Week 11 injected Change Request **CR-01** for Domain C: support a third customer tier (**`TEMP_PERMIT`** — Temporary International Permit Drivers) limited to **1 active rental** for **up to 3 days**, permitted **only** when an active, non-expired record in an external **file-based Insurance Waiver Register (CSV/TSV)** covers the driver, vehicle class, and requested rental period. Rollout must be controlled by feature flag **`temp.permit.enabled`** (default **OFF**) to allow safe dark launching and zero-redeploy rollback.

In Milestone 2–3, `RentalPolicy.validate(RentalPeriod, long)` was deliberately designed as a pure, stateless, in-memory rule checker inside `com.fleetrental.domain`, and `com.fleetrental.domain` is enforced by CI to have zero outward dependencies ($I = 0.0$).

---

## 2. Decision
We absorb **CR-01 primarily by extension** while keeping `RentalPolicy` pure and preserving our 4×4 Permitted-Dependency Matrix:
1. **Pure Policy Extension (`com.fleetrental.domain.TempPermitRentalPolicy`):** Implements `RentalPolicy` to enforce only the stateless numeric caps (`maxConcurrent = 1`, `maxDays = 3`).
2. **Dedicated Waiver Port & Gate (`com.fleetrental.domain`):** Introduce `InsuranceWaiverRegister` (domain-owned port), `InsuranceWaiverRecord` and `WaiverCheckResult` (immutable value objects), and `InsuranceWaiverGate` (evaluates fail-closed waiver eligibility for `(customerId, vehicleClass, period)`).
3. **Real File Adapter (`com.fleetrental.infrastructure.FileInsuranceWaiverAdapter`):** Implements `InsuranceWaiverRegister`, parsing real CSV and TSV files from disk and translating missing files (`REGISTER_UNAVAILABLE`), malformed lines (`REGISTER_CORRUPTED`), revoked entries (`REVOKED`), and expired windows (`EXPIRED`) fail-closed.
4. **Feature Flag Port (`com.fleetrental.domain.FeatureFlagProvider` & `com.fleetrental.infrastructure.ConfigFeatureFlagProvider`):** Checked by `FleetRentalCoordinator` **before** calling `InsuranceWaiverGate` so that when `temp.permit.enabled` is OFF (default), `TEMP_PERMIT` requests are refused immediately with `FEATURE_DISABLED` without performing any file I/O.

---

## 3. Alternatives Considered

| Alternative | Description | Why Rejected |
| :--- | :--- | :--- |
| **Option A: Perform CSV/TSV File Lookup Inside `TempPermitRentalPolicy.validate(...)`** | Widen `RentalPolicy.validate(...)` to accept `customerId`, `vehicleClass`, and a file path or reader. | Violates SRP and ISP (forces `IndividualRentalPolicy` and `CorporateRentalPolicy` to accept unused parameters), couples pure domain policies to file I/O, and slows down unit tests. |
| **Option B: Hardcode `if (tier == TEMP_PERMIT)` File Parsing & Flag Check in `FleetRentalCoordinator`** | Read the CSV file directly inside `com.fleetrental.application.FleetRentalCoordinator`. | Violates DIP, OCP, and our automated 4×4 forbidden-import gate (`application` cannot depend on `infrastructure` file mechanics). |
| **Option C: Build CR-01 on a Long-Lived Feature Branch Without a Feature Flag** | Keep `TEMP_PERMIT` off `main` until launch day instead of merging behind `temp.permit.enabled=false`. | Breaks Continuous Integration, causes merge conflicts as `main` evolves, and removes the ability to roll back via config without redeploying code. |

---

## 4. Consequences

### Benefits
* **88% Zero-Touch Stability:** 30 of 34 existing Milestone 3 classes remain 100% untouched—proving our layered SOLID architecture absorbs real change by extension.
* **Pure Unit Tests + Real Boundary Tests:** `TempPermitRentalPolicy` stays fast and pure for Stage 2 unit tests, while `FileInsuranceWaiverAdapter` is verified against real CSV/TSV files in Stage 3 boundary tests (`BC-01`–`BC-08`).
* **Zero-Redeploy Rollback:** Toggling `temp.permit.enabled=false` immediately disables `TEMP_PERMIT` bookings before touching the waiver file.

### Costs & Trade-Offs
* **Temporary Flag Complexity:** Adds a conditional flag check in `FleetRentalCoordinator` and requires both Flag-OFF and Flag-ON end-to-end test journeys (`E2E-01`–`E2E-04`) until the flag is retired.
* **Additional Overload for Vehicle Class:** Adding a `reserveVehicle(..., String vehicleClass)` overload preserves 100% backward compatibility with Milestone 1–3 callers (`TC-01`–`TC-19`) while supplying vehicle class for CR-01 waiver verification.

---

## 5. Verification
Verified automatically across all 5 stages of `scripts/check.sh` in GitHub Actions:
* **Stage 1:** Confirms `domain` still has zero outward imports and `application` never imports `infrastructure`.
* **Stage 2:** All 25 unit & legacy characterisation checks (`TC-01`–`TC-19`, `CT-01`–`CT-06`) pass.
* **Stage 3:** All 8 real boundary contract tests (`BC-01`–`BC-08`) pass against real temp CSV/TSV files.
* **Stage 4:** All 4 E2E Flag OFF/ON journeys (`E2E-01`–`E2E-04`) pass.
* **Stage 5:** Packages release artefact with SHA-256 checksum.
