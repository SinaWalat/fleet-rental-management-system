# Deliverable 4.3: Boundary Contract Tests, Feature Flag Rollout & Five-Stage CI/CD Pipeline (Chapter 13)

## 1. Boundary & Contract Test Suite Specification (Sections 13.1–13.2)

These **8 contract tests (`BC-01`–`BC-08`)** execute against the **real** `FileInsuranceWaiverAdapter` (reading real temporary CSV/TSV files created on disk via `Files.createTempFile`) and the **real** `LegacyDriverDirectoryAdapter` wired to fault-injecting provider stubs.

| Test ID | Boundary Adapter | Realistic Input / Fault | Expected Contract Translation | Invariant Verified |
| :--- | :--- | :--- | :--- | :--- |
| **BC-01** | `FileInsuranceWaiverAdapter` | Valid CSV file: `DRV-T1,SEDAN,2026-12-01,2026-12-31,ACTIVE` covering `[Dec 10, Dec 13)` | `APPROVED` with matching `InsuranceWaiverRecord` | Real CSV comma splitting, ISO date parsing, and inclusive coverage window work end-to-end. |
| **BC-02** | `FileInsuranceWaiverAdapter` | Valid TSV (tab-separated) file: `DRV-T2\tSUV\t2026-12-01\t2026-12-31\tACTIVE` | `APPROVED` with matching `InsuranceWaiverRecord` | Real TSV delimiter detection works without code changes. |
| **BC-03** | `FileInsuranceWaiverAdapter` | Expired CSV waiver (`validTo = 2026-12-11` for rental `[Dec 10, Dec 13)`) | `EXPIRED` | Rejects waiver whose coverage ends before rental end date. |
| **BC-04** | `FileInsuranceWaiverAdapter` | Revoked CSV waiver (`status = REVOKED` even though dates cover rental) | `REVOKED` | Revoked records never pass validation regardless of date range. |
| **BC-05** | `FileInsuranceWaiverAdapter` | Active waiver for `SEDAN` when driver requests `SUV` (or driver absent from file) | `NOT_FOUND` | Enforces exact `(driverId, vehicleClass, dateWindow)` matching. |
| **BC-06** | `FileInsuranceWaiverAdapter` | Path points to a non-existent file (`NoSuchFileException`) | `REGISTER_UNAVAILABLE` | Catches real `IOException` and fails closed without throwing an unchecked crash. |
| **BC-07** | `FileInsuranceWaiverAdapter` | Corrupted file line (`DRV-T1,SEDAN,NOT_A_DATE` — missing columns / bad date) | `REGISTER_CORRUPTED` | Detects malformed records during real parsing and fails closed. |
| **BC-08** | `LegacyDriverDirectoryAdapter` | Provider throws `LegacyServiceException("HTTP 503 Service Unavailable — timeout")` | `SERVICE_UNAVAILABLE` | External outage translated cleanly; domain never sees provider exceptions. |

### Why Mocking the File Parser or HTTP Client Defeats a Boundary Test (Section 13.9)
Mocking the file reader, CSV/TSV parser, or HTTP client inside an integration test replaces the exact boundary code that fails in production with an artificial in-memory assumption. If your mock returns a pre-built `InsuranceWaiverRecord`, your test never verifies file-path resolution, UTF-8/line-ending handling, delimiter splitting (`,` vs `\t`), `DateTimeParseException` handling on corrupted dates, or `NoSuchFileException` translation. Boundary tests exist specifically to exercise the **real adapter translation code** against real files and realistic failure payloads.

---

## 2. Four End-to-End User Journeys & Feature Flag Rollout (`temp.permit.enabled`) (Sections 13.3, 13.6–13.7)

Feature flag **`temp.permit.enabled`** defaults to **`false` (OFF)**.

| Journey ID | Flag State | Scenario (Given / When) | Expected End-to-End Outcome & State Invariance |
| :--- | :---: | :--- | :--- |
| **E2E-01** | **OFF** *(Default)* | Existing `INDIVIDUAL` & `CORPORATE` customers book vehicles; then a `TEMP_PERMIT` customer attempts a booking (with a sentinel register that throws if called). | `INDIVIDUAL` and `CORPORATE` bookings succeed normally. `TEMP_PERMIT` is cleanly refused with `FEATURE_DISABLED` **before consulting the waiver file**; repository size unchanged; 0 notifications sent for the refused request. |
| **E2E-02** | **ON** | Flag enabled + valid CSV waiver covering `DRV-T1`, `SEDAN`, `[Dec 10, Dec 13)`. Driver reserves `VEH-201` (`SEDAN`) for 3 days (exact max cap). | Booking **confirmed**, saved in `RentalRepository`, notification delivered & audit-logged via `AuditLoggingNotificationDecorator`. |
| **E2E-03** | **ON** | Flag enabled; test (a) 4-day booking (exceeds 3-day cap), (b) 2nd concurrent booking (exceeds 1-car cap), and (c) booking with expired waiver. | All 3 attempts **rejected** (`DURATION_EXCEEDED`, `QUOTA_EXCEEDED`, `WAIVER_EXPIRED`); existing bookings untouched; 0 extra notifications sent. |
| **E2E-04** | **ON** | Flag enabled; one valid booking already exists; waiver register file is replaced with corrupted content (`BAD_LINE_NO_DELIMITERS`). `TEMP_PERMIT` driver attempts booking. | System **fails closed** with `WAIVER_REGISTER_CORRUPTED`; zero crash; existing repository bookings remain 100% intact. |

### Rollback & Flag Retirement Plan
* **Instant Rollback (Zero Redeployment):** Set `temp.permit.enabled=false` in runtime configuration (or environment variable `FLEET_TEMP_PERMIT_ENABLED=false`) and reload configuration. All new `TEMP_PERMIT` bookings immediately return `FEATURE_DISABLED` before touching the waiver register, while existing `INDIVIDUAL`/`CORPORATE` traffic and already-confirmed rentals remain unaffected.
* **Flag Retirement (Once Permanent):** After production stability is confirmed over one full billing cycle:
  1. Remove the `featureFlags.isEnabled("temp.permit.enabled")` branch and `FEATURE_DISABLED` outcome from `FleetRentalCoordinator`.
  2. Delete `ConfigFeatureFlagProvider` and `FeatureFlagProvider` (if no other flags remain).
  3. Retire the Flag-OFF refusal test (`E2E-01` disabled assertion) while keeping `TempPermitRentalPolicy`, `InsuranceWaiverGate`, `FileInsuranceWaiverAdapter`, `BC-01`–`BC-08`, and `E2E-02`–`E2E-04` permanently.

---

## 3. Five-Stage CI/CD Pipeline Design (Sections 13.4–13.5 & 13.8)

```mermaid
flowchart LR
    S1["Stage 1: Compile & Architecture Gate\n(Required Docs + 4x4 Forbidden Imports +\nNo Public setStatus + javac Java 17)"]
    S2["Stage 2: Fast Unit & Legacy Suite\n(TC-01..TC-12 SOLID +\nTC-13..TC-19 Patterns +\nCT-01..CT-06 Legacy Seam)"]
    S3["Stage 3: Boundary & Contract Suite\n(BC-01..BC-08 Real CSV/TSV Files &\nAdapter Outage/Corruption Faults)"]
    S4["Stage 4: E2E Flag OFF / ON Journeys\n(E2E-01 Flag OFF, E2E-02 Valid ON,\nE2E-03 Limits/Expired, E2E-04 Corrupted)"]
    S5["Stage 5: Release Artefact Packaging\n(Build fleet-rental.jar + Manifest +\nSHA-256 Checksum & Test Evidence)"]

    S1 -->|"PASS"| S2 -->|"PASS"| S3 -->|"PASS"| S4 -->|"PASS"| S5
```

All five stages are automated inside **`scripts/check.sh`** and executed by **GitHub Actions** on every push and Pull Request (fail-fast: any stage failure halts the pipeline immediately with exit code `1`).

### Continuous Integration vs. Continuous Delivery vs. Continuous Deployment
* **Continuous Integration (CI):** Developers merge small, frequent Pull Requests into `main`, triggering automated build, architecture checks, and tests (Stages 1–4) on every commit to detect integration and regression defects within minutes.
* **Continuous Delivery (CD):** Extends CI by automatically packaging a verified, release-ready artefact (Stage 5) that *can* be deployed to production at any moment, while retaining a **manual business/operator approval gate** before production release (combined with dark-launching CR-01 behind `temp.permit.enabled=false`).
* **Continuous Deployment:** Extends Continuous Delivery by removing the manual release gate—every commit that passes all automated pipeline stages is deployed straight to production automatically (requiring strong telemetry, automated canary checks, and instant feature-flag rollback).
