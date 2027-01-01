# Deliverable 4.1: Legacy Code Characterisation, Seam & Safe Refactoring Plan (Chapter 11)

## 1. Legacy Smell & Hidden-Dependency Diagnosis (`LegacyLateReturnFineReport`)

Before refactoring, the starter legacy report generator (`LegacyLateReturnFineReport.generateReport(List<LegacyReturnEntry> entries)`) exhibits four classic legacy-code smells (Sections 11.1–11.2):

1. **Hidden System-Clock Dependency:** Calls `LocalDate.now()` directly inside the report loop to calculate overdue days for unreturned vehicles, making output non-deterministic and impossible to verify repeatably in automated tests.
2. **Mixed Responsibilities (Long Method):** Combines overdue-day arithmetic, grace-period rules, hardcoded penalty rates (`$40/day` for `INDIVIDUAL` after 1-day grace; `$25/day` for `CORPORATE` after 2-day grace), running totals, and ASCII table formatting inside one monolithic method.
3. **Hardcoded Conditional Branching:** Uses an `if ("CORPORATE".equals(...)) ... else` cascade rather than an extensible policy structure.
4. **Silent Fallback Defect (`SD-01`):** Any unrecognised or third customer tier (such as `TEMP_PERMIT`) falls straight into the `else` branch and is silently billed at the `INDIVIDUAL` penalty rate (`$40/day`, 1-day grace).

---

## 2. Characterisation Test Specification Table (Section 11.3)

Per Chapter 11, **characterisation tests pin what the legacy code actually does today**—not what we wish it did—so structural refactoring cannot introduce accidental regressions.

| Test ID | Scenario & Focus | Arrange (Entries & Reference Date via Seam) | Act | Pinned Current Output / Assertion |
| :--- | :--- | :--- | :--- | :--- |
| **CT-01** | Empty Input List | `entries = []`, `asOf = 2026-12-14` | `generateReport(entries, asOf)` | Contains header `LATE_RETURN_FINE_REPORT (AS_OF=2026-12-14)`, line `NO_RECORDS`, and footer `TOTAL_FINE=$0`. |
| **CT-02** | Individual Exact Grace Boundary (1 day late) | `RNT-101`, `INDIVIDUAL`, due `2026-12-10`, returned `2026-12-11` | `generateReport(entries, 2026-12-14)` | 1 day late falls within 1-day grace → billable `0d`, row shows `RNT-101 \| INDIVIDUAL \| late=1d \| billable=0d \| fine=$0`, `TOTAL_FINE=$0`. |
| **CT-03** | Individual Over Grace (2 days late) | `RNT-102`, `INDIVIDUAL`, due `2026-12-10`, returned `2026-12-12` | `generateReport(entries, 2026-12-14)` | 2 days late minus 1-day grace = `1d` × `$40` → `fine=$40`, `TOTAL_FINE=$40`. |
| **CT-04** | Corporate Exact Grace Boundary (2 days late) | `RNT-103`, `CORPORATE`, due `2026-12-10`, returned `2026-12-12` | `generateReport(entries, 2026-12-14)` | 2 days late falls within 2-day grace → billable `0d`, `fine=$0`, `TOTAL_FINE=$0`. |
| **CT-05** | Unreturned Corporate Vehicle Using Clock Seam (4 days late) | `RNT-104`, `CORPORATE`, due `2026-12-10`, `returnDate = null`, `asOf = 2026-12-14` | `generateReport(entries, 2026-12-14)` | Seam supplies `2026-12-14` → 4 days late minus 2-day grace = `2d` × `$25` → `fine=$50`, `TOTAL_FINE=$50`. |
| **CT-06** | **Pinned Defect `SD-01`**: Third/Unknown Tier Hits Fallback `else` | `RNT-105`, `TEMP_PERMIT`, due `2026-12-10`, returned `2026-12-13` | `generateReport(entries, 2026-12-14)` | Hits `else` branch (1-day grace, `$40/day`) → 3 days late → `2d` × `$40` = `fine=$80`, `TOTAL_FINE=$80` (pinned verbatim). |

---

## 3. Suspected Defect Log (`SD-01`)

| Defect ID | Location | Observed Legacy Behaviour | Policy Risk | Handling Rule During Refactoring |
| :--- | :--- | :--- | :--- | :--- |
| **SD-01** | `LegacyLateReturnFineReport` / `LateReturnFineCalculator` (`else` branch) | Any tier code other than `"CORPORATE"` (including `"TEMP_PERMIT"` or corrupted codes) falls into the `else` branch and is billed `$40/day` after a 1-day grace period. | Charges `TEMP_PERMIT` drivers an unapproved default penalty rate instead of applying a business-approved tariff or failing closed. | **Do NOT silently change during structural refactoring.** Current behaviour is pinned in **CT-06** and escalated to the Requirement Owner for an explicit product decision in a dedicated behavioural change request. |

---

## 4. Exact Seam Design & Small-Step Refactoring Sequence (Sections 11.4–11.6)

### Object / Parameter Seam (Zero Public API Change)
Existing callers continue calling the exact public entry point:
```java
public String generateReport(List<LegacyReturnEntry> entries) {
    return generateReport(entries, LocalDate.now());
}
```
A **package-private overloaded seam** in `com.fleetrental.infrastructure` accepts an explicit `LocalDate referenceDate`:
```java
String generateReport(List<LegacyReturnEntry> entries, LocalDate referenceDate)
```
Tests inside `src/test/java/com/fleetrental/infrastructure/LegacyReportCharacterisationChecks.java` invoke the package-private seam directly to eliminate `LocalDate.now()` flakiness without widening the public API.

### Step-by-Step Behaviour-Preserving Refactoring Sequence
1. **Step 0 — Introduce Seam & Lock Characterisation Harness:** Add the package-private `generateReport(entries, referenceDate)` overload, keep `generateReport(entries)` delegating to `LocalDate.now()`, and write all 6 characterisation checks (`CT-01`–`CT-06`). Verify all 6 pass.
2. **Step 1 — Extract Method (`computeDaysLate`, `computeBillableDays`, `computeFineDollars`):** Isolate overdue-day and penalty arithmetic from the formatting loop while preserving the exact `if ("CORPORATE") ... else` semantics (`SD-01` untouched). Re-run `CT-01`–`CT-06` → green.
3. **Step 2 — Extract Method (`formatLine`, `formatHeader`, `formatFooter`):** Separate report text rendering from aggregation logic. Re-run `CT-01`–`CT-06` → green.
4. **Step 3 — Extract Class (`LateReturnFineCalculator`):** Move the pure calculation methods into `com.fleetrental.infrastructure.LateReturnFineCalculator` so `LegacyLateReturnFineReport` becomes a thin coordinator/formatter delegating calculations. Re-run `CT-01`–`CT-06` → green.
