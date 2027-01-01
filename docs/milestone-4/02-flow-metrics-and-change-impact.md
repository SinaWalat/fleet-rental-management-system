# Deliverable 4.2: Empirical Agile Flow Metrics & CR-01 Change-Impact Analysis (Chapter 12)

## 1. Team Measurement Contract (Sections 12.1–12.4)

To ensure every flow metric is auditable and consistent across Sprints 1–3, our team enforces the following **Measurement Contract**:

| Metric | Start Trigger | End Trigger | Unit & Source of Truth |
| :--- | :--- | :--- | :--- |
| **Lead Time** | Work item enters `Ready` column on the sprint backlog / milestone plan. | Pull Request merged into `main` with green GitHub Actions CI gate (`./scripts/check.sh`). | Hours (calendar/working tracking in sprint board + Git merge timestamps). |
| **Cycle Time** | Developer checks out the feature branch (`git checkout -b ...`) and begins active work (`In Progress`). | Pull Request peer-reviewed, CI green, and merged to `main` (`Done`). | Hours (first branch commit to PR merge timestamp). |
| **Throughput** | Start of Sprint window. | End of Sprint window. | Merged, DoD-verified PRs / completed deliverables per Sprint. |
| **Work-In-Progress (WIP)** | Item enters `In Progress` or `In Review`. | Item moves to `Done` (merged to `main`). | Active concurrent items (capped at **WIP Limit = 2**). |
| **Work-Item Age** | Item enters `In Progress`. | Current inspection point (for items not yet merged). | Hours elapsed since branch creation. |

---

## 2. Empirical Flow Metrics Across Sprints 1 & 2 (PR #1–PR #5)

| PR / Work Item | Sprint | Branch | Lead Time | Cycle Time | Peak WIP | CI / Review Outcome |
| :--- | :---: | :--- | :---: | :---: | :---: | :--- |
| **PR #1** (M1 Foundation, UML, Plan & CI) | Sprint 1 | `docs/m1-team-agreements` | 18.0 hrs | 10.5 hrs | 2 | Green CI on first merge. |
| **PR #2** (M2 SOLID Model & Ports) | Sprint 1 | `feat/m2-solid-architecture` | 14.0 hrs | 5.5 hrs | 2 | Caught mutable `Map` leak; fixed & green. |
| **PR #3** (M2 TDD, 12 AAA Checks & Retro) | Sprint 1 | `feat/m2-tdd-and-retro` | 12.5 hrs | 4.5 hrs | 2 | Caught missing fault `attempts()` check; fixed & green. |
| **PR #4** (M3 Adapter, Decorator & State) | Sprint 2 | `feat/m3-design-patterns` | 10.5 hrs | 4.0 hrs | 2 | CI caught missing `throws NotificationDeliveryException`; fixed in 10 min. |
| **PR #5** (M3 4-Layer Refactor, ADR-001 & CI Gate) | Sprint 2 | `feat/m3-layered-architecture-adr` | 9.0 hrs | 3.5 hrs | 2 | Zero branch conflicts; green CI on first push. |

### Flow Summary & Interpretation
* **Throughput:** Sprint 1 delivered **3 merged PRs** (M1 + M2 foundation/SOLID/TDD); Sprint 2 delivered **2 larger architectural PRs** (34 classes partitioned across 4 layers + 7 new pattern tests + `ADR-001`).
* **Cycle Time Trend:** Dropped steadily from **10.5 hrs (PR #1)** → **5.0 hrs avg (Sprint 1 PR #2–#3)** → **3.75 hrs avg (Sprint 2 PR #4–#5)**. Enforcing WIP = 2 and adopting Sprint 1's *merge-before-branching* + *contract-first specs* rules eliminated rework and rebase queues.
* **Work-Item Age:** No active PR exceeded **11 hours** in Sprint 2, preventing stale branches and merge-conflict accumulation.

### Two Ways Velocity or Commit Counts Can Be Misused (Section 12.6)
1. **Gaming Metrics (Goodhart's Law):** If a team is graded on raw commit count or story points completed, developers artificially split trivial edits into dozens of meaningless commits or inflate story-point estimates—destroying forecast accuracy while adding zero customer value.
2. **Cross-Team / Individual Comparison Weaponisation:** Treating velocity or commits-per-developer as an individual productivity score discourages pairing, thorough PR reviews, and architectural refactoring (like Milestone 3's 4-layer cleanup, which improves quality while producing fewer new features).

---

## 3. CR-01 Change-Impact Analysis (`TEMP_PERMIT` Drivers — Section 12.7)

**Injected Requirement (`CR-01`, Domain C):** Support a third customer tier — **Temporary International Permit Drivers (`TEMP_PERMIT`)** — limited to **max 1 active rental** for **up to 3 days**, permitted **only** if an active, non-expired record in a **file-based Insurance Waiver Register (CSV/TSV)** covers the driver, vehicle class, and requested rental dates, controlled by feature flag **`temp.permit.enabled` (default OFF)**.

### Revised Assumptions Audit (Milestone 1–3 vs. CR-01)

| Milestone 1–3 Assumption | Status for CR-01 | Architectural Rationale |
| :--- | :---: | :--- |
| **`RentalPeriod` enforces `[start, end)` half-open intervals** | **Still Holds (100% Untouched)** | Date arithmetic and overlap detection are completely tier-agnostic. |
| **5-State `RentalLifecycle` & `RentalRepository` storage** | **Still Holds (100% Untouched)** | `TEMP_PERMIT` bookings follow the identical `REQUESTED → CONFIRMED → ACTIVE → COMPLETED/CANCELLED` lifecycle and conflict checks. |
| **`AuditLoggingNotificationDecorator` & partial-failure policy** | **Still Holds (100% Untouched)** | Notification logging and `CONFIRMED_NOTIFICATION_FAILED` apply uniformly to all tiers. |
| **Only two customer tiers exist (`INDIVIDUAL`, `CORPORATE`)** | **Revised (Small Extension)** | Add `TEMP_PERMIT` constant to `CustomerTier`, map `"ACTIVE\|TEMP"` in `LegacyDriverDirectoryAdapter`, and add `TempPermitRentalPolicy` implementing `RentalPolicy`. |
| **`RentalPolicy.validate(period, activeCount)` is sufficient for all tier rules** | **Revised (Separation of Concerns)** | **Crucial Design Decision:** `RentalPolicy` is intentionally pure, stateless, and synchronous (it checks duration and quota caps only). Checking an external CSV/TSV file for `(customerId, vehicleClass, period)` requires I/O and failure translation (`EXPIRED`, `REVOKED`, `REGISTER_CORRUPTED`, `REGISTER_UNAVAILABLE`). Polluting `RentalPolicy` with file I/O would violate SRP/ISP and break pure unit tests. Instead, we add a dedicated **`InsuranceWaiverGate`** calling a domain-owned **`InsuranceWaiverRegister`** port, guarded by **`FeatureFlagProvider`**. |

---

## 4. Updated UML Class & Package Change-Footprint Diagram (CR-01)

```mermaid
flowchart TB
    subgraph UNTOUCHED["1. 100% UNTOUCHED Existing Classes (Zero Lines Changed)"]
        U1["domain: RentalPeriod, RentalRecord, RentalLifecycle,\n5 RentalState classes, IndividualRentalPolicy, CorporateRentalPolicy,\nAvailabilityResult, RentalRepository, DateProvider, NotificationSender"]
        U2["infrastructure: InMemoryRentalRepository, SystemDateProvider,\nAuditLogNotificationSender, AuditLoggingNotificationDecorator"]
        U3["ui: FleetRentalConsoleView"]
    end

    subgraph MINIMAL["2. MINIMALLY MODIFIED Existing Classes (Small Targeted Edits)"]
        M1["domain: CustomerTier (+ TEMP_PERMIT enum constant)"]
        M2["infrastructure: LegacyDriverDirectoryAdapter (+ ACTIVE|TEMP mapping)"]
        M3["application: FleetRentalCoordinator (+ optional FeatureFlag & InsuranceWaiverGate hook)"]
        M4["ui: FleetRentalCompositionRoot (+ wires TempPermitPolicy, Flag & FileWaiverAdapter)"]
    end

    subgraph NEW["3. NEW Classes, Ports & Adapters Added by Extension (CR-01)"]
        N1["domain: TempPermitRentalPolicy (1 car / 3 days)"]
        N2["domain: FeatureFlagProvider (port) & InsuranceWaiverRegister (port)"]
        N3["domain: InsuranceWaiverRecord (VO), WaiverCheckResult (VO) & InsuranceWaiverGate"]
        N4["infrastructure: FileInsuranceWaiverAdapter (real CSV/TSV reader) & ConfigFeatureFlagProvider"]
    end

    M4 -->|"wires"| M3
    M4 -->|"wires"| N1
    M4 -->|"wires"| N4
    M3 -->|"delegates TEMP_PERMIT check"| N3
    M3 -->|"checks temp.permit.enabled"| N2
    N3 -->|"queries port"| N2
    N4 -.->|"implements domain ports (DIP)"| N2
    N1 -.->|"implements RentalPolicy (OCP)"| U1
```

**Change-Footprint Proof (LO1 & LO2):** Out of **34 existing Milestone 3 classes**, **30 classes (88%) remain 100% untouched**, only **4 boundary/wiring classes** receive small targeted extensions, and all new CR-01 logic is isolated in **8 new cohesive classes/interfaces** that obey our 4×4 Permitted-Dependency Matrix.
