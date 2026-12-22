# SIH26027 Production Product Requirements Document (PRD)

**Version:** 2.0  
**Date:** 8 December 2026  
**Status:** Team baseline for engineering, evaluation, and production onboarding  
**Audience:** Five-member engineering team, railway domain reviewers, and release stakeholders

---

## 1. Executive Summary

SIH26027 (*AI-Powered Automatic Block Planning to Maximize Asset Availability for Train Operations on Indian Railways*) targets coordinated maintenance block planning across **Engineering (Track)**, **Signal & Telecommunication (S&T)**, and **Traction Distribution (TRD)**.

The system ingests maintenance and defect demand from **TMS**, **SMMS**, and **TDMS**; train timetables, corridor occupancy, and goods-train forecasts from **COA**; and existing or requested blocks from **BDMS**. It produces feasible, auditable **weekly and monthly integrated maintenance block plans** that improve critical asset availability while honoring railway safety and operating constraints.

This document specifies a **production-grade architecture and product contract**, not a throwaway demo. At the same time, it solves a practical delivery reality: live railway endpoints, division-specific rule values, and production identity infrastructure are authority-owned inputs that arrive during railway onboarding. To allow rigorous engineering and verification immediately without compromising safety, the product enforces a strict **Two-Mode Operational Architecture**:

- **Reference / Pre-Production Mode (`dev`, `sit-sandbox`):** Runs end-to-end against explicitly watermarked, sanitized reference fixtures and reference policy bundles derived from public Indian Railways manuals. Every UI screen, API payload, and export is visibly stamped `NON_PRODUCTION_REFERENCE`.
- **Authorized Production Mode (`prod`):** Enforces fail-fast startup guards that refuse test fixtures, mock identities, and unapproved policy bundles. Requires signed railway source contracts, owner-approved policy catalogues, railway OIDC identity integration, and formal user acceptance before operational use.

---

## 2. Official Domain Glossary (Indian Railways / CRIS Context)

All team members, schemas, code, and AI prompts must use these exact definitions to avoid cross-module ambiguity:

| Term | Full Name & Domain Meaning |
|---|---|
| **TMS** | **Track Management System** (Engineering / Civil) — track asset registry, inspection records, track geometry defects, and track maintenance demand. |
| **SMMS** | **Signal Maintenance Management System** (S&T) — signaling & telecom asset inventory, failure logs, preventive maintenance schedules, and gear disconnection needs. |
| **TDMS** | **Traction Distribution Management System** (Electrical / TRD) — Overhead Equipment (OHE) and Power Supply Installation (PSI) assets, tower-wagon work, defects, and power block demand. |
| **COA** | **Control Office Application** (Operations) — train charting, working timetable, corridor occupancy, coaching/freight running forecasts, and traffic regulation context. |
| **BDMS** | **Block & Disconnection Management System** (Cross-Departmental) — unified workflow for requesting, tracking, and recording Traffic Blocks, Power Blocks, and S&T Disconnections. |
| **Traffic Block (Corridor Block)** | Formal stoppage of train movements on a specified track/line within a block section (Station A to Station B) for a bounded time window. |
| **Power Block (OHE Block)** | Switching off and earthing of the 25 kV AC Overhead Equipment supply over a designated **Elementary Section** by the Traction Power Controller (TPC). |
| **Elementary Section** | Electrical subdivision of OHE isolated by section insulators/switches. Its boundaries often differ from signaling block-section boundaries and may span multiple tracks or yard crossovers. |
| **S&T Disconnection** | Formal isolation of interlocking gears, track circuits, axle counters, or point machines during track or signaling work, requiring explicit reconnection before normal signaling resumes. |
| **Integrated Maintenance Block** | Synchronized block window allowing compatible Engineering, S&T, and TRD works to execute concurrently within one corridor closure. |
| **Shadow Block** | Secondary compatible maintenance work scheduled concurrently behind or adjacent to a primary major block to maximize corridor utilization without introducing an additional traffic interruption. |

---

## 3. Problem, Product Goal, and Outcome Measures

### 3.1 Core Problem

Engineering, S&T, and TRD plan maintenance work and request blocks largely in silos. Uncoordinated requests cause repeated corridor closures, fragmented setup/clearance time, preventable train delays, lower asset availability, and delayed remediation of safety-critical defects.

### 3.2 Product Goal

Given an approved corridor/division scope, frozen data snapshot, effective policy catalogue version, and planning horizon (weekly or monthly), generate a feasible, independently validated, explainable block plan that:

1. Schedules the highest-priority eligible work within due windows without violating any hard safety or operational rule;
2. Maximizes criticality-weighted asset availability by bundling compatible cross-departmental work (including shadow blocks) and reducing duplicated infrastructure occupation;
3. Quantifies expected passenger and freight train-path impact from COA data;
4. Explains why every scheduled task was placed where it was, and provides verified evidence for every unscheduled task;
5. Enables planners to run **what-if scenarios**, compare alternatives, propose manual revisions, execute role-governed approvals, and generate auditable review/export packets.

### 3.3 Outcome Measures

All performance comparisons must use the **identical input snapshot, corridor scope, horizon, and policy version**.

| Measure | Definition |
|---|---|
| **Critical asset availability** | Approved criticality-weighted available asset-minutes divided by eligible horizon asset-minutes. |
| **Maintenance completion rate** | Eligible tasks scheduled within due windows, broken down by department, criticality tier, and overdue days. |
| **Infrastructure occupation** | Gross task-minutes vs. net unique corridor/track/OHE-elementary-section closure minutes (including setup, clearance, and restoration buffers). |
| **Coordination / bundling ratio** | Reduction in distinct block windows and duplicated setup/clearance overhead relative to the accepted current-process baseline. |
| **Train service impact** | Forecast affected passenger and freight train paths and owner-approved delay/regulation metric from COA data. |
| **Plan integrity** | Percentage of approved/exported plans passing the independent validator (production gate: strictly 100%). |
| **Data quality health** | Source freshness lag, completeness %, quarantined rows, unresolved ID/location mappings, and reconciliation deltas. |

> **Honesty Rule:** If an owner-accepted current-process baseline is unavailable for a snapshot, the UI and exports must display `Baseline Unavailable`. Synthetic test-fixture results must never be reported as live railway operational gains.

---

## 4. Users and Operating Roles

| Role | Primary Responsibilities | Server-Enforced Boundaries |
|---|---|---|
| **Data Steward** | Monitors source imports, resolves quarantined records, maintains effective-dated asset/location crosswalks. | Cannot modify safety policy or approve operational plans. |
| **Department Planner** (Engg / S&T / TRD) | Reviews departmental backlog, task priorities, protection needs, candidate windows, and unassigned reasons; submits revision requests. | Scoped to assigned department and division/corridor; cannot self-approve cross-departmental corridor blocks. |
| **Corridor / Block Planner** | Freezes snapshots, runs weekly/monthly solves and what-if scenarios, inspects multi-department bundles, reviews timetable impact, proposes coordinated revisions. | Cannot alter hard safety rules; cannot approve own revisions when separation-of-duties applies. |
| **Approver** | Records authorized accept/reject/request-revision decisions for validated revisions. | Must hold railway-mapped approval authority for scope; blocked if validation failed/stale or if actor created the revision (separation of duties). |
| **Safety / Operations Reviewer** | Authors, reviews, and certifies versioned constraint policy catalogues; audits validation failures. | Policy changes require signed version bump; cannot bypass audit trail. |
| **Auditor** | Read-only inspection of immutable snapshots, policy/solver/validator lineage, review decisions, and exports. | Strictly read-only. |
| **Platform Administrator** | Manages deployment config, secrets, backups, monitoring, and identity mapping. | Cannot edit railway safety policy values or approve plans. |

---

## 5. System Scope and Operational Boundary

### 5.1 In Scope

1. Isolated, versioned source adapters for **TMS, SMMS, TDMS, COA, and BDMS** (supporting both authorized live connectors and strictly isolated reference file/mock-REST adapters for non-production testing).
2. Canonical, versioned domain model incorporating **dual railway topology** (Block Section / Track / Chainage + OHE Elementary Section + Interlocking Zone) and **block-protection coupling** (Traffic, Power, S&T Disconnection, Work Compatibility Matrix).
3. Idempotent import pipeline with watermarks, revision reconciliation, row-level quarantine, data freshness checks, and SHA-256 content lineage.
4. Immutable `PlanningSnapshot` freezing before every optimization run.
5. Asynchronous Java **OR-Tools CP-SAT** optimization engine for weekly and monthly horizons, supporting cancellation, staged objectives, incumbent capture, and verified infeasibility diagnostics.
6. **What-If Scenario Simulation** and side-by-side **Plan Revision Comparison** for corridor controllers.
7. Separately implemented **Independent Plan Validator** (`assurance` module) evaluating every generated and manually revised candidate against signed, versioned policies.
8. Accessible React + TypeScript planner workspace with corridor timeline, department backlog, data stewardship queue, explainability panels, comparison view, review/approval workflow, and auditable packet exports.
9. Production security (OIDC, RBAC + corridor/department scoping, separation of duties), append-only audit trail, observability, backup/restore, runbooks, and controlled rollout gates.

### 5.2 Explicit Safety Boundary (Out of Scope)

- The software is a **decision-support and planning system**. It does **not** grant, sanction, extend, cancel, or release live blocks; operate signaling, interlocking, or 25 kV traction power equipment; or bypass any authorized Indian Railways official or procedure.
- Automated downstream handoff (e.g., submitting an approved package to BDMS/COA) is **disabled by default** and activates only after separate written signoff covering interface, authorization, acknowledgement, retry, and rollback.
- No Large Language Model (LLM) is permitted in the optimization, safety validation, policy selection, or approval decision path.

---

## 6. End-to-End Operational Workflow

1. **Ingest & Reconcile:** Scheduled or on-demand `ingest-worker` jobs pull source revisions via isolated adapters, validate schema/units/timezones, map external IDs through effective-dated crosswalks, quarantine invalid/ambiguous rows, and record provenance hashes without mutating prior revisions.
2. **Freeze Snapshot:** A planner selects corridor scope, horizon (weekly/monthly), and active policy version to freeze an immutable `PlanningSnapshot` binding exact source revisions and data-quality status.
3. **Optimize Asynchronously:** Submitting a plan job creates a durable `plan_jobs` record. A `solve-worker` atomically claims the job, invokes CP-SAT under bounded time/memory limits, captures the best feasible incumbent, and records explicit status (`OPTIMAL`, `FEASIBLE`, `INFEASIBLE`, `MODEL_INVALID`, `UNKNOWN`, `CANCELLED`).
4. **Validate Independently:** Immediately after solving (and after every manual revision), `IndependentPlanValidator` recomputes every applicable hard rule directly from the immutable snapshot and policy bundle without importing optimizer code. Any hard-rule failure, expired policy, or missing required field blocks approval.
5. **Inspect & Simulate (What-If):** Planners review the corridor timeline, OHE/S&T couplings, train impact, objective breakdown, unassigned-task evidence, and baseline metrics. Planners may run derived what-if scenarios (e.g., emergency defect injection, freight surge, alternate window) and compare revisions side-by-side.
6. **Revise, Approve & Export:** Authorized manual edits create a new immutable `PlanRevision` and trigger mandatory revalidation. Authorized approvers record decisions with server-checked separation of duties. Approved plans can be exported as verifiable review packets (and handed off via transactional outbox only once explicitly enabled).

---

## 7. Functional Requirements

| ID | Requirement | Verifiable Acceptance Criteria |
|---|---|---|
| **FR-01** | Five isolated source adapters (TMS, SMMS, TDMS, COA, BDMS) behind one `SourceAdapter` port. | Contract tests pass for all 5 sources; every normalized record carries source ID, revision, extraction timestamp, timezone, and provenance hash. |
| **FR-02** | Idempotent ingestion and non-destructive reconciliation of edits, cancellations, duplicates, and late arrivals. | Replaying an identical source revision produces zero duplicate canonical rows; updates create new revisions without altering historical snapshots. |
| **FR-03** | Dual topology, block-protection coupling, and data-quality quarantine. | Every task maps cleanly to block section/track/chainage and (when required) OHE elementary section & S&T zone; ambiguous or missing safety-critical fields quarantine the row and block approval. |
| **FR-04** | Immutable `PlanningSnapshot` creation for weekly and monthly horizons. | Snapshot persists exact source revisions, topology version, policy version, objective config, data-quality summary, and canonical SHA-256 hash; DB triggers block mutation. |
| **FR-05** | Bounded asynchronous CP-SAT optimization across Engineering, S&T, and TRD. | Respects all hard rules from the policy catalogue (conflicts, OHE/S&T coupling, work compatibility, resources, train paths, buffers); reports honest solver status, bounds, assignments, and unassigned work. |
| **FR-06** | Independent validation of every generated and manually edited plan revision. | Validator has zero compile-time or runtime dependency on `optimizer` (verified by ArchUnit); failed, stale, or unknown validation strictly blocks approval and approved export. |
| **FR-07** | Full explainability and verified unassigned-task diagnostics. | Every assignment exposes priority breakdown, policy rule IDs, and bundle peers; unassigned tasks expose verified reason codes (or `UNKNOWN` — never guessed prose). |
| **FR-08** | What-if scenario simulation and side-by-side plan comparison. | Planner can submit a bounded what-if delta against an existing snapshot and compare two revisions across asset availability, scheduled tasks, occupation minutes, and train impact. |
| **FR-09** | Revisioned human review, role-checked approval, and separation of duties. | Manual edits create immutable child revisions; creator cannot self-approve when policy requires separation; every state change writes an append-only audit event. |
| **FR-10** | Controlled auditable export and disabled-by-default handoff. | Export packets embed snapshot, source, policy, solver, validator, and approval hashes/versions plus `NON_PRODUCTION_REFERENCE` watermark outside `prod`; handoff remains disabled until signed off. |
| **FR-11** | Matched baseline comparison. | Compares candidate against current-process/as-submitted baseline on identical snapshot/horizon/policy; displays `Baseline Unavailable` when no approved baseline exists. |
| **FR-12** | Two-mode safety enforcement and production operational controls. | `prod` startup fails closed on test fixtures, local auth bypasses, or unapproved policies; OIDC RBAC, health/readiness probes, metrics, structured redacted logs, and backup/restore are verified. |

---

## 8. Optimization & Predictive AI Governance

### 8.1 Constraint Optimization (Primary Decision Engine)

- Engine: **Google OR-Tools CP-SAT (Java)** using explicit integer time units (default: integer epoch minutes; configurable finer granularity only via contract version bump, never silent rounding).
- **Hard Constraints** (sourced strictly from the versioned policy catalogue — never hardcoded constants in solver code):
  1. Track/line non-overlap and spatial chainage clearance;
  2. Work compatibility matrix (permitted vs. mutually exclusive cross-department & heavy-machine combinations, shadow-block rules);
  3. Block-protection coupling (mandatory Power Block over affected OHE Elementary Section; mandatory S&T Disconnection over affected interlocking zone);
  4. Approved timetable/train-movement clearance and existing committed BDMS blocks;
  5. Mandatory setup, OHE earthing/energization, S&T reconnection, and post-work caution/restoration buffers;
  6. Departmental crew, track-machine (e.g., CSM/BCM/TRT), and tower-wagon capacity calendars;
  7. Precedence/dependency ordering between linked tasks.
- **Staged Lexicographic Objective Order** (configurable per owner-approved objective profile):
  1. Zero hard-rule violations (prerequisite, never traded for score);
  2. Maximize completion of mandatory / safety-critical tasks within due windows;
  3. Minimize criticality-weighted asset unavailability and total unique corridor occupation minutes;
  4. Minimize approved passenger and freight train-service impact;
  5. Maximize compatible cross-department bundling (Integrated / Shadow Blocks) and minimize fragmentation.
- **Status Discipline:** Report `OPTIMAL` **only** when the solver proves optimality across all configured stages. Report time-limited incumbents honestly as `FEASIBLE` with optimality gap/bounds. Never mislabel `UNKNOWN` (timeout with no incumbent) as `INFEASIBLE`.

### 8.2 Predictive Machine Learning Policy

- **Default production baseline:** Constrained CP-SAT optimization with transparent, versioned multi-factor priority scoring (defect severity, overdue age, asset criticality class, failure recurrence count).
- **Predictive ML risk scoring (Phase 5+ optional extension):** Disabled until railway data owners provide authorized, representative labeled failure history and approve calibration, drift monitoring, bias review, and deterministic fallback behavior. Predictive scores may inform soft ranking only — never override hard safety rules or approval gates. Never train or report predictive accuracy from synthetic test fixtures.

---

## 9. Non-Functional Requirements & Release Acceptance

| Area | Production Target & Verification |
|---|---|
| **Safety & Correctness** | 100% of approved/exported revisions pass independent validation; ArchUnit enforces validator independence in CI. |
| **Performance & Scale** | Weekly & monthly solve budgets, concurrent planner load, and import throughput targets benchmarked reproducibly in `qa/optimizer-benchmarks/` and `qa/performance/` before UAT exit. |
| **Resilience** | Durable DB job queues (`FOR UPDATE SKIP LOCKED`) with lease expiry and fencing; worker crash recovers safely without duplicate side effects; tested PostgreSQL backup/restore and rollback drill. |
| **Security & Privacy** | OIDC/OAuth2 integration, least-privilege DB/service roles, TLS everywhere, runtime secret injection, zero secrets/PII in logs/fixtures, dependency + container + secret scans passing in CI. |
| **Accessibility & UX** | WCAG 2.1 AA keyboard navigation and contrast on dense timeline views; explicit timezone (`Asia/Kolkata` / UTC), chainage direction, units, freshness warnings, and non-production banner. |
| **Auditability** | Database triggers prevent modification/deletion of snapshots, revisions, reviews, and audit events; every export is cryptographically traceable to inputs and versions. |

---

## 10. Delivery Gates & Owner-Decision Register

### 10.1 Delivery Gates

| Gate | Milestone | Exit Criteria |
|---|---|---|
| **Gate 0** | Bootstrap & Alignment | Repo skeleton compiles, `AGENTS.md` + `CODEOWNERS` active, local Docker stack (PostgreSQL + Mock OIDC + Prism) boots cleanly. |
| **Gate 1** | Contract Freeze (`v0.1.0-contracts`) | Domain JSON schemas, Java `contracts` module, `policy.schema.json`, `openapi.yaml`, and sanitized fixture pack v1 frozen and verified by all 5 owners. |
| **Gate 2** | Independent Module Green | All 5 modules build and pass unit, contract, and ArchUnit tests independently (UI verified on Prism mock; Optimizer & Validator on fixture pack). |
| **Gate 3** | Vertical Slice Integration | Full end-to-end flow running live: import -> snapshot -> CP-SAT solve -> independent validate -> timeline UI -> manual revision -> revalidate -> approve -> export. |
| **Gate 4** | Production-Readiness Verification | All 5 sources, what-if/comparison, cancellation, infeasible diagnostics, load/recovery tests, security scans, accessibility audit, and `prod` fail-fast guards pass. |
| **Gate 5** | Railway Onboarding & UAT | Live owner-signed TMS/SMMS/TDMS/COA/BDMS contracts, approved policy catalogue, railway OIDC & hosting verified in SIT/UAT. |
| **Gate 6** | Shadow Run & Controlled Go-Live | Parallel shadow run vs. current manual process closes discrepancies; written release approval; handoff remains disabled until separately authorized. |

### 10.2 Decisions Requiring Named Railway Owners (Before Gate 5/6)

1. Target division/corridor scope and authoritative master IDs for block sections, tracks, chainage, assets, and OHE elementary sections.
2. Signed TMS, SMMS, TDMS, COA, and BDMS interface specifications, delivery cadence, service accounts, and data classification.
3. Corridor-scoped safety/operating policy values (buffers, work compatibility, protection rules, exception authority) and named policy approvers.
4. Railway OIDC identity provider, post-to-role mapping, corridor scoping, and separation-of-duties rules.
5. Target hosting environment, CPU/OS architecture (for OR-Tools JNI binaries), network egress allowlists, secret manager, retention, and RTO/RPO targets.
6. Accepted current-process baseline definition, objective trade-off weights, and UAT/shadow/handoff signatories.

---

## 11. References

- SIH26027 Problem Statement — Ministry of Railways (Smart India Hackathon)
- Indian Railways Permanent Way Manual (IRPWM): <https://rb.indianrailways.gov.in/uploads/codesmanual/IRPWM/PermanentWayManual_index.htm>
- Indian Railways Block Working Rules (Chapter XIV): <https://indianrailways.gov.in/railwayboard/uploads/directorate/safety/ECR_SR/ECR_SR_CH14_Eng.pdf>
- Indian Railways Operating Manual (Integrated Maintenance Blocks): <https://cr.indianrailways.gov.in/uploads/files/1619158130680-OPTG%20MANUAL.pdf#page=96>
- Spring Boot 4.2.0 System Requirements (Java 17–27; project baseline Java 25 LTS): <https://docs.spring.io/spring-boot/system-requirements.html>
- Google OR-Tools CP-SAT Java Documentation: <https://developers.google.com/optimization/cp/cp_solver/>
