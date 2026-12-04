# Deliverable 1.5: Team Agreement, Definition of Done & Repository Workflow

## 1. Definition of Done (Template C.4)

A backlog item or milestone deliverable is only moved to **Done** when every criterion below is satisfied:

| Category | Required Completion Criteria |
| :--- | :--- |
| **Scope & Behavior** | All confirmed business rules and acceptance examples (`Given / When / Then / State Afterwards`) match the Story Card without undocumented scope creep. |
| **OO Design & Encapsulation** | No raw mutable collection exposure, no console I/O in domain classes, and all domain invariants (`INV-1`–`INV-6`) are enforced by the owning class. |
| **Verification & Tests** | Automated checks (`./scripts/check.sh` and `FleetRentalChecks`) compile cleanly on Java 17 and pass with zero warnings or errors. |
| **Documentation Alignment** | UML Class Diagram, wireframes, and Markdown documentation match the exact class names, method signatures, and outcome codes in `src/`. |
| **Git & Peer Review** | Changes are committed on a feature branch with clear commit messages, reviewed via Pull Request by a teammate, and pass GitHub Actions CI before merging to `main`. |

---

## 2. Team Agreement & Kanban Workboard Policy (Template C.7)

### Working Agreements
* **Communication:** Daily 10-minute async status check (completed, next up, blockers) and a 20-minute mid-sprint sync before PR freeze.
* **Branching Strategy:** `main` is always clean and runnable. All work happens on short-lived branches (`docs/...`, `feat/...`, `fix/...`) merged via Pull Request.
* **Respecting Capacity:** Neither teammate commits to tasks beyond the 16-hour Net Planning Budget; the 3-hour Uncertainty Buffer is only touched when an explicit blocker occurs.
* **Shared Ownership:** Both teammates understand the UML model, acceptance examples, and capacity math so either can explain any section during the in-class walkthrough.

### Kanban Workflow & WIP Limits

```text
[ Backlog ]  -->  [ Ready (WIP: 2) ]  -->  [ Building (WIP: 2) ]  -->  [ Review (WIP: 2) ]  -->  [ Done ]
```

| Column | Explicit WIP Limit | Entry Policy | Exit Policy |
| :--- | :---: | :--- | :--- |
| **Backlog** | Unlimited | Prioritized item with clear Epic & rationale. | Story Card / scope drafted and estimated. |
| **Ready** | **2 items** | Passes INVEST check with confirmed rules & assumptions. | Assigned to an owner with available Sprint capacity. |
| **Building** | **2 items** (max 1 per member) | Active branch created; owner actively developing/writing. | Local `./scripts/check.sh` passes; PR opened. |
| **Review** | **2 items** | PR open with description linked to Story/Task ID and green CI. | Teammate completes PR checklist and approves. |
| **Done** | Unlimited | Meets full Definition of Done (Template C.4). | Merged into `main`; branch deleted. |

---

## 3. Pull Request Peer Review Evidence (Template C.8)

| Field | Review Record |
| :--- | :--- |
| **PR Title & Branch** | `PR #1: Add Team Agreements, DoD, and Finalize Milestone 1` (`docs/m1-team-agreements` → `main`) |
| **Author** | Sina Walat |
| **Reviewer** | Elaf Mustafa |
| **Reviewed Deliverables** | `02-initial-domain-model.md`, `03-backlog-and-acceptance.md`, `05-team-agreements-and-dod.md`, `src/main/java/com/fleetrental/*`, `scripts/check.sh` |
| **Automated Gate Status** | `Milestone 1 Verification Gate` (`./scripts/check.sh` + Java 17 `FleetRentalChecks`) — **PASS** |

### Behavior & Scope Consistency Checklist
* [x] **UML ↔ Code Parity:** Verified that `FleetRentalCoordinator`, `RentalRecord`, `RentalPeriod`, `CustomerTier`, `RentalOutcome`, and `AvailabilityResult` signatures in `02-initial-domain-model.md` match `src/main/java/com/fleetrental/`.
* [x] **Half-Open Interval Boundary `[start, end)`:** Verified that `AQ-03` (`[10, 14)` followed by `[14, 18)`) returns `AVAILABLE` in both the Markdown specification and `FleetRentalChecks.checkAQ03AdjacentBoundary()`.
* [x] **Read-Only State Guarantee:** Verified that `checkAvailability(...)` never mutates `activeRentals` across `AQ-01`–`AQ-05`, and `getActiveRentalsSnapshot()` throws `UnsupportedOperationException` on `.clear()`.
* [x] **Scope Discipline:** Verified that payment, login, and SQL persistence remain strictly in the "Deliberately Deferred" column of `01-vision-and-scope.md`.

### Reviewer Notes & Resolution
* **Review Finding 1:** Confirmed that `AQ-05` explicitly covers both equal (`start == end`) and reversed (`start > end`) dates without throwing an unhandled exception out of `checkAvailability`.
* **Review Finding 2:** Confirmed that `04-wireframes-and-plan.md` deducts a 20% Coordination & Admin Reserve (`4.0 hrs`) and leaves an explicit `3.0 hrs` Uncertainty Buffer within the `16.0 hrs` Net Planning Budget.
* **Outcome:** Approved and merged into `main`.
