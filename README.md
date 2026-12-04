# Fleet Rental Management System

**Module:** SE506 — Object Oriented Development and Agile Practices  
**Institution:** University of Kurdistan Hewlêr (UKH), Department of Computer Science and Engineering  
**Module Leader:** Dr. Polla Abdulhamid Fattah  
**Selected Domain:** Domain C — Fleet Vehicle Rental & Dispatch System  
**Current Milestone:** Project Milestone 1 (Sprint 0 — Kickoff)

---

## Team Members

| Name | Role (Sprint 0 / Sprint 1) |
| :--- | :--- |
| **Sina Walat** | Domain Modeling, Architecture & Repository Lead |
| **Elaf Mustafa** | Product Backlog, Acceptance Testing & QA Lead |

---

## Project Overview

The **Fleet Rental Management System** enables dispatch officers to inspect vehicle availability and reserve fleet vehicles for **Individual Member** and **Corporate Account** customers while strictly enforcing tier rental quotas, maximum duration limits, and non-overlapping half-open date intervals `[start, end)`.

Milestone 1 establishes the bounded project vision, diagnoses and fixes encapsulation leaks in the starter `FleetRentalCoordinator` monolith, defines the ordered product backlog and Sprint 1 vertical slice (`US-02`: Read-Only Availability Enquiry), documents low-fidelity wireframes and capacity planning, and enforces repository quality through an automated CI gate.

---

## Milestone 1 Deliverables Navigation

| Deliverable | Document | Summary |
| :--- | :--- | :--- |
| **1.1 Vision & Scope** | [`docs/milestone-1/01-vision-and-scope.md`](docs/milestone-1/01-vision-and-scope.md) | Vision statement, scope boundary table, constraints vs. assumptions, and 2 decision notes with revisit triggers. |
| **1.2 Initial OO Domain Model** | [`docs/milestone-1/02-initial-domain-model.md`](docs/milestone-1/02-initial-domain-model.md) | Monolith smell diagnosis, domain invariants, Mermaid UML Class Diagram, and valid/conflicting scenario walkthroughs. |
| **1.3 Backlog & Acceptance** | [`docs/milestone-1/03-backlog-and-acceptance.md`](docs/milestone-1/03-backlog-and-acceptance.md) | 6-item ordered backlog (`US-01`–`US-05`, `EN-01`), INVEST check, Sprint 1 Story Card (Template C.2), and 5 Acceptance Examples (Template C.3). |
| **1.4 Wireframes & Plan** | [`docs/milestone-1/04-wireframes-and-plan.md`](docs/milestone-1/04-wireframes-and-plan.md) | Low-fidelity wireframes (Views A, B, C) and Capacity-Aware Sprint 1 Task Breakdown (Template C.6). |
| **1.5 Team Agreements & DoD** | [`docs/milestone-1/05-team-agreements-and-dod.md`](docs/milestone-1/05-team-agreements-and-dod.md) | Definition of Done (Template C.4), Kanban WIP policy (Template C.7), and Pull Request Peer Review evidence (Template C.8). |
| **Starter Code (Java 17)** | [`src/`](src/) | Encapsulated Java 17 domain starter classes and plain-Java verification checks. |
| **Automated CI Gate** | [`scripts/check.sh`](scripts/check.sh) & [`.github/workflows/ci.yml`](.github/workflows/ci.yml) | Automated Markdown structure validation and Java compilation/check runner. |

---

## Repository Structure

```text
fleet-rental-management-system/
├── README.md
├── .github/
│   └── workflows/
│       └── ci.yml
├── docs/
│   └── milestone-1/
│       ├── 01-vision-and-scope.md
│       ├── 02-initial-domain-model.md
│       ├── 03-backlog-and-acceptance.md
│       ├── 04-wireframes-and-plan.md
│       └── 05-team-agreements-and-dod.md
├── scripts/
│   └── check.sh
└── src/
    ├── main/java/com/fleetrental/
    └── test/java/com/fleetrental/
```

---

## Running the Verification Gate Locally

```bash
chmod +x scripts/check.sh
./scripts/check.sh
```

This script verifies that every required Milestone 1 Markdown file and heading exists, compiles the Java 17 domain starter classes, and runs the plain-Java invariant and boundary checks.
