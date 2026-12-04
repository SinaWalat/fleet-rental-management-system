# Deliverable 1.1: Project Vision, Scope Boundaries & Decision Notes

## 1. Vision Statement

The **Fleet Rental Management System** equips **fleet dispatch officers** to inspect vehicle availability and confirm reservations for Individual Member and Corporate Account customers accurately on the first attempt—eliminating double-booked vehicles, zero-day or reversed rental periods, and manual tier-quota errors—within the controlled operational boundary of a single-depot fleet reservation service managing date-based `[start, end)` vehicle allocations without billing, GPS telemetry, or maintenance workflows.

---

## 2. Scope Boundary Table

| Scope Category | Capabilities Included | Rationale |
| :--- | :--- | :--- |
| **1. Baseline Starter Capability** | • Encapsulated domain model replacing the monolithic `FleetRentalCoordinator`.<br>• Immutable `RentalPeriod` value object enforcing valid half-open date intervals `[start, end)` (`start < end`).<br>• Tier policy rules for **Individual Member** (max 1 concurrent active rental, max 7 days) and **Corporate Account** (max 5 concurrent active rentals, max 30 days).<br>• Reservation creation returning a structured `RentalOutcome` value object instead of console strings or raw mutable `ArrayList` references. | Establishes core object-oriented encapsulation, removes all starter monolith smells, and protects domain invariants before adding user-facing slices. |
| **2. Selected Next Vertical Slice (Sprint 1)** | • **`US-02`: Read-Only Vehicle Availability Enquiry** — Dispatch officers check whether a specific vehicle is available across a requested `[start, end)` date range.<br>• Returns a clear, side-effect-free `AvailabilityResult` (`AVAILABLE`, `UNAVAILABLE`, or `INVALID_PERIOD`) with conflict details while guaranteeing zero state mutation. | Delivers an immediately testable, low-risk, end-to-end slice that validates `RentalPeriod` boundary logic (empty, overlapping, adjacent, different vehicle, and invalid periods) before expanding booking workflows. |
| **3. Deliberately Deferred Capabilities** | • Payment gateway integration, pricing engines, and invoicing.<br>• User authentication, role-based access control (RBAC), and customer self-service portals.<br>• Multi-depot vehicle transfers, fleet maintenance scheduling, and live GPS/telematics tracking.<br>• Persistent SQL database storage and distributed concurrency locking. | Keeps Sprint 0 and Sprint 1 tightly focused on core OO domain modeling, invariants, and iterative Agile delivery without premature infrastructure complexity. |

---

## 3. Fixed Technical Constraints vs. Temporary Assumptions

### Fixed Technical Constraints
* **Domain Language & Runtime:** Core domain classes and verification checks use **Java 17** standard libraries only (`java.time.LocalDate`, immutable collections) with zero external framework dependencies.
* **Interval Semantics:** All rental periods follow strict half-open date interval semantics `[start, end)`, meaning `start` is inclusive, `end` is exclusive (same-day handoff allowed), and `start` must be strictly before `end`.
* **Encapsulation & Separation of Concerns:** Domain classes must never expose mutable internal collections (`ArrayList`) and must never perform console I/O (`System.out.println`).
* **Repository Quality Gate:** All deliverables live in version-controlled Markdown with automated verification via `scripts/check.sh` and GitHub Actions CI.

### Temporary Assumptions
* **Single-Depot Fleet:** All vehicles belong to one central dispatch depot with unique vehicle identifiers (e.g., `VEH-101`).
* **Static Tier Quotas:** Individual Members are capped at **1 active rental / 7 days max**, and Corporate Accounts are capped at **5 active rentals / 30 days max** until business stakeholders approve custom corporate contracts.
* **Single-Threaded Dispatch Execution:** Sprint 1 assumes sequential, single-operator requests without simultaneous multi-officer race conditions.
* **Volatile In-Memory State:** Active rental records reside in memory during Sprint 0–1 testing and reset between executions.

---

## 4. Decision Notes

### Decision Note 1: In-Memory Rental Repository for Sprints 0–1
* **Choice:** Store active `RentalRecord` objects inside a private, encapsulated in-memory list (`List<RentalRecord>`) managed by `FleetRentalCoordinator`, returning only unmodifiable snapshots when queried.
* **Rationale:** Eliminates database setup overhead during early sprints, keeps unit and acceptance verification fast and deterministic, and isolates domain invariant testing from persistence concerns.
* **Current Limitation:** Rental records do not persist across application restarts and cannot be shared across multiple running server instances.
* **Revisit Trigger:** Revisit and introduce a repository interface backed by PostgreSQL once **Milestone 2/3** completes core booking, cancellation, and return workflows and requires durable storage across sessions.

### Decision Note 2: Date-Only Half-Open Intervals `[start, end)`
* **Choice:** Model rental durations using whole calendar dates (`LocalDate`) with half-open interval semantics `[start, end)` rather than hourly `LocalDateTime` timestamps.
* **Rationale:** Aligns directly with the domain specification's `[start, end)` rule, simplifies overlap detection (`a.start < b.end && b.start < a.end`), eliminates timezone ambiguity, and enables clean back-to-back adjacent rentals where Vehicle A's return day equals Vehicle B's pickup day.
* **Current Limitation:** Cannot represent same-day hourly rentals or turnaround cleaning buffers shorter than one full day.
* **Revisit Trigger:** Revisit if dispatch operations introduce hourly rentals or require a mandatory multi-hour vehicle inspection/cleaning gap between consecutive customers.
