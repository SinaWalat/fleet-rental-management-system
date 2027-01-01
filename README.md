# Fleet Rental Management System (SE506)

**Team:** Sina Walat & Elaf Mustafa  
**Course:** SE506 — Object Oriented Development and Agile Practices (UKH)

## Milestones Delivered
* **Milestone 1 (Foundation & Encapsulation):** Vision, scope boundaries, encapsulated 6-class UML model, 5 Given/When/Then acceptance examples, Views A–C wireframes, Sprint 1 capacity plan, DoD, and Kanban WIP policy (`docs/milestone-1/`).
* **Milestone 2 (SOLID & TDD):** Code-smell analysis, `RentalPolicy` (SRP/OCP/LSP), narrow ISP/DIP ports (`RentalRepository`, `DateProvider`, `NotificationSender`), `FleetRentalCompositionRoot`, partial-failure policy, 2 Red-Green-Refactor cycles, 12 AAA checks (`TC-01`–`TC-12`) with 4 Test Doubles, and Sprint 1 Retrospective (`docs/milestone-2/`).
* **Milestone 3 (Design Patterns & 4-Layer Architecture):**
  * **Adapter & Decorator:** `LegacyDriverDirectoryAdapter` (fail-closed translation for valid, unknown, corrupted, and outage cases), `AuditLoggingNotificationDecorator`, and declined Abstract Factory justification (`docs/milestone-3/01-adapter-and-creational-patterns.md`).
  * **Strategy vs. State:** 5-state `RentalLifecycle` (`REQUESTED → CONFIRMED → ACTIVE → COMPLETED / CANCELLED`) with zero public `setStatus(...)`, AAA checks `TC-13`–`TC-19`, and Observer/Command risk analysis (`docs/milestone-3/02-strategy-and-state-models.md`).
  * **4-Layer Package Architecture & ADR:** `com.fleetrental.{domain, application, infrastructure, ui}`, 4×4 Permitted-Dependency Matrix, REP/CCP/CRP & ADP/SDP/SAP justification, Entities vs. Value Objects (`docs/milestone-3/03-layered-package-architecture.md`), `docs/ADR-001-layered-architecture.md`, and Sprint 2 Retrospective (`docs/milestone-3/04-sprint-2-retrospective.md`).

## Automated Verification Gate
Run all Markdown checks, 4-layer forbidden-import checks, Java 17 compilation, and all 19 AAA test cases (`TC-01`–`TC-19`) locally:

    ./scripts/check.sh
