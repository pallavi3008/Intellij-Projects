# SIH26027 Parallel Implementation & AI-Assisted Execution Plan

**Version:** 2.0  
**Date:** 8 December 2026  
**Team Size:** 5 Contributors (`Member 1` through `Member 5`)  
**Purpose:** Step-by-step execution sequence, zero-collision ownership matrix, and AI-assisted development playbook enabling all five team members to build, verify, and integrate the SIH26027 production codebase in parallel without merge conflicts or blocking dependencies.

**Companion Documents:**
- [01_SIH26027_Production_PRD.md](./01_SIH26027_Production_PRD.md)
- [02_SIH26027_System_and_Codebase_Architecture.md](./02_SIH26027_System_and_Codebase_Architecture.md)
- [../AGENTS.md](../AGENTS.md)

---

## 1. How Five Developers Build in Parallel Without Collisions

When five developers use AI coding tools on the same repository, merge conflicts and broken builds happen for four predictable reasons: overlapping file edits, uncoordinated contract changes, waiting on another member's incomplete module, and AI tools hallucinating outdated framework APIs.

This plan eliminates all four through **five mechanical defenses**:

| Failure Mode | Built-In Defense in This Plan |
|---|---|
| **Two people/AI sessions edit the same file** | **Exclusive Path Ownership (`CODEOWNERS`):** Every directory and contract file has exactly one direct editor. No shared folder allows simultaneous edits. |
| **Waiting on `backend/pom.xml` changes** | **Pre-Populated Parent BOM (Phase 0):** Member 3 declares all pinned latest stable dependencies (Java 25 LTS, Spring Boot `4.2.0`, OR-Tools `9.15.6755`, Jackson 3 `3.1.8`, Flyway `12.11.0`, Testcontainers `2.0.5`, ArchUnit `1.5.1`, Spotless `3.12.0`, Maven Enforcer `3.7.0`) in `backend/pom.xml` on Day 1 so Members 1, 2, and 5 rarely need parent-POM changes during parallel sprints. |
| **Frontend blocked waiting for Backend** | **Contract-First Prism Mock Server (Phase 1):** Member 3 freezes `contracts/api/openapi.yaml` and Member 5 boots a Prism mock container (`http://localhost:4010`). Member 4 generates TypeScript types and builds the entire UI in parallel from Day 5 without waiting for Spring controllers or PostgreSQL. |
| **Optimizer & Validator blocked waiting for Service/DB** | **Pure Java Contracts + Sanitized Fixtures (Phase 1):** Member 1 freezes `backend/contracts` (pure Java 25 LTS, zero Spring/DB dependencies) and `data/test-fixtures/`. Members 2 and 5 build and unit-test their entire engines locally against those fixtures from Day 5. |
| **AI violates boundaries or hallucinates Spring Boot 3 / Jackson 2** | **Automated CI Guardrails + `AGENTS.md`:** Maven Enforcer (`bannedDependencies`), ArchUnit (`qa/contracts/`), OpenAPI TS drift checks, Spotless auto-formatting, and strict per-member AI prompt templates enforce rules automatically on every PR. |

---

## 2. Visual Parallel Execution Sequence (Phase 0 -> Phase 6)

```mermaid
flowchart TD
    P0["Phase 0 (Days 1-2): Repo Bootstrap, BOM, Local Docker & Alignment"] --> G0{"Gate 0: Build + Local Stack Green"}
    G0 --> P1A["M5: Freeze policy.schema.json + Reference Policy"]
    G0 --> P1B["M1: Freeze Domain Schemas + backend/contracts + Fixtures v1"]
    G0 --> P1C["M3: Freeze contracts/api/openapi.yaml + errors.yaml"]
    P1A --> P1B
    P1B --> P1C
    P1C --> G1{"Gate 1: Contract Freeze Tag (v0.1.0-contracts)"}

    G1 --> P2M1["M1 (Parallel): 5 Source Adapters, Crosswalks, Quarantine"]
    G1 --> P2M2["M2 (Parallel): CP-SAT Core Model, Dual Topology, Staged Obj"]
    G1 --> P2M3["M3 (Parallel): Service Wave A - DB V001-V006, API Spine, SKIP LOCKED"]
    G1 --> P2M4["M4 (Parallel): Core UI on Prism Mock - Imports, Planning, Timeline"]
    G1 --> P2M5["M5 (Parallel): Independent Validator, ArchUnit, Enforcer, CI"]

    P2M1 --> G2{"Gate 2: All 5 Modules Independently Green"}
    P2M2 --> G2
    P2M3 --> G2
    P2M4 --> G2
    P2M5 --> G2

    G2 --> P3W["Phase 3 Start (Days 11-12): Vertical Slice Wiring (M3 Lead + All Review)"]
    P3W --> G3{"Gate 3: Live End-to-End Vertical Slice Passing"}

    G3 --> P3M1["M1: Full Reconciliation, Late/Out-of-Order & Freshness"]
    G3 --> P3M2["M2: stopSearch Cancel, Infeasible Core, Benchmarks & Unpack"]
    G3 --> P3M3["M3: Wave B - V007 Triggers, SoD, What-If, Compare, Outbox"]
    G3 --> P3M4["M4: What-If/Diff UI, Explainability, Review/Approval, WCAG A11y"]
    G3 --> P3M5["M5: Testcontainers E2E, Security/Load QA, Runbook & Prod Guard"]

    P3M1 --> G4{"Gate 4: Production-Readiness Verification"}
    P3M2 --> G4
    P3M3 --> G4
    P3M4 --> G4
    P3M5 --> G4

    G4 --> P5["Phase 5: Railway Owner Endpoints, Signed Policies, OIDC & UAT"]
    P5 --> G5{"Gate 5: UAT & Owner Signoffs"}
    G5 --> P6["Phase 6: Shadow Operation, Discrepancy Closure & Controlled Go-Live"]
```

---

## 3. Master Parallel Sequence Matrix (Who Does What, When)

Use this matrix as the team's daily coordination board. Each phase starts **only after the previous Gate passes**.

| Phase & Window | Member 1 (Contracts & Ingestion) | Member 2 (CP-SAT Optimizer) | Member 3 (Spring Service & API) | Member 4 (Planner Frontend) | Member 5 (Assurance, QA & Infra) | Synchronization Gate |
|---|---|---|---|---|---|---|
| **Phase 0**<br>Days 1–2<br>*Bootstrap* | Draft canonical glossary, dual-topology rules, and source field matrix (`docs/data-dictionary.md`). | Verify Java 25 LTS + OR-Tools `9.15.6755` JNI smoke test (`--enable-native-access=ALL-UNNAMED`) on team OS + Linux container; draft CP-SAT model design. | Initialize repo, `./mvnw`, parent `backend/pom.xml` (Java 25 LTS + Spring Boot `4.2.0` + pre-populated BOM + Spotless `3.12.0`), empty 5-module skeleton, `CODEOWNERS`, `AGENTS.md`. | Scaffold React `19.3.1` + TS `7.0.2` + Vite `8.4.1` app, routing shell, design tokens, Vitest `5.1.2`/Playwright `1.65.2` config, `openapi-typescript` `7.13.0` script. | Build `infra/local/docker-compose.yml` (Postgres 18 mounted at `/var/lib/postgresql` + Mock OIDC + Prism), base GitHub Actions CI workflows, policy rule ID list. | **Gate 0:** `./mvnw verify`, `npm test`, and `docker compose up` pass on clean clone. |
| **Phase 1**<br>Days 3–5<br>*Contract Freeze* | *(Day 3-4)* Freeze `contracts/domain/*.json`, Java `backend/contracts` (incl. `CanonicalHash` & policy DTOs mirroring M5), and `data/test-fixtures/` v1. | *(Day 4-5)* Review `backend/contracts` & fixtures; confirm integer-minute & OHE/S&T coupling suitability; build fixture loader harness. | *(Day 4-5)* Freeze `contracts/api/openapi.yaml` & `errors.yaml` covering all `/api/v1` endpoints; verify Prism mock serves valid examples. | *(Day 5)* Run `npm run generate:api` against frozen `openapi.yaml`; verify typed API client talks to Prism mock on `:4010`. | *(Day 3)* Freeze `contracts/policy/policy.schema.json` + watermarked `reference/` policy bundle FIRST so M1 can mirror DTOs; wire OpenAPI & JSON Schema lint in CI. | **Gate 1:** Tag `v0.1.0-contracts`. All 5 members sign off; parallel wave unlocked. |
| **Phase 2 (Wave A)**<br>Days 6–10<br>*Pure Parallel Core* | Implement `SourceAdapter` port, reference file/JSON adapters, 5 system mappers (`tms/smms/tdms/coa/bdms`), idempotency, quarantine evaluator, unit tests. | Implement `CpSatPlanningEngine`: candidate windows, dual-topology no-overlap, OHE/S&T coupling, work compatibility/shadow blocks, lexicographic stages, unit tests on fixtures. | **Wave A Spine:** Flyway `V001`–`V006`, JPA/JDBC repos, `SKIP LOCKED` job claimer, Snapshot/Job/Plan/Review use cases, Dev OIDC auth seam, core REST controllers. | Build core screens against Prism mock: Non-Prod Banner, Login/Role context, Import & Quarantine Steward page, Snapshot & Weekly/Monthly Job form, Corridor Timeline + Backlog. | Implement `DefaultIndependentPlanValidator` (zero optimizer imports), `SignedPolicyLoader`, **ArchUnit** boundary suite, Maven Enforcer rules, adversarial conflict fixtures & CI gates. | **Gate 2:** Every module independently passes unit, contract, and ArchUnit tests on `main`. |
| **Phase 3 (Integration + Wave B)**<br>Days 11–17<br>*Wire & Harden* | **Days 11–12:** Support M3 wiring of reference adapters.<br>**Days 13–17:** Complete reconciliation edge cases (reopened defects, cancellations, out-of-order revisions, effective-dated crosswalks, freshness SLA). | **Days 11–12:** Support M3 wiring of `CpSatPlanningEngine` in `solve-worker`.<br>**Days 13–17:** Add `stopSearch()` cancellation, single-worker `solveWithAssumptions()` infeasible core, baseline evaluator, monthly benchmarks (`qa/optimizer-benchmarks/`). | **Days 11–12 (Lead):** Wire M1+M2+M5 in `backend/service`; connect M4 to live Spring API (**Gate 3**).<br>**Days 13–17 (Wave B):** `V007` append-only triggers, lease fencing tests, Separation of Duties, What-If & Compare endpoints, Export packets, Outbox (disabled), `StartupSafetyGuard`, Actuator probes. | **Days 11–12:** Switch `VITE_API_BASE_URL` from Prism to live Spring Boot API; fix integration mismatches.<br>**Days 13–17:** Build What-If & Plan Comparison view, Explainability/Unassigned Evidence drawer, Revision Diff + Approval workflow, stale/timeout/infeasible UX, WCAG 2.1 AA audit. | **Days 11–12:** Validate live vertical slice with independent validator.<br>**Days 13–17:** Build Testcontainers E2E suite (`qa/integration/`), RBAC/SoD/prod-guard negative tests (`qa/security/`), load & worker-crash recovery tests (`qa/performance/`), Dockerfile w/ OR-Tools unpack, runbooks. | **Gate 3 (Day 12):** Live end-to-end slice green.<br>**Gate 4 (Day 17):** Full hardening & verification green. |
| **Phase 4**<br>Days 18–20<br>*Verification & Polish* | Verify all 5 source schemas, data-dictionary completeness, and quarantine recovery scenarios. | Finalize weekly & monthly scale benchmarks and native fat-JAR Linux x86_64/ARM64 verification. | Verify DB restore, migration idempotency, OpenAPI 100% alignment, redacted structured logging, and `prod` fail-fast boot checks. | Run Playwright E2E flows across all roles, keyboard accessibility audit, zero console/network errors, empty/stale/error state checks. | Run full CI release pipeline: SAST, dependency/license/container/secret scans, failover/lease recovery report, release checklist evidence. | **Gate 4 Exit:** Production-ready candidate release tag (`v1.0.0-rc1`). |
| **Phase 5–6**<br>*Onboarding & Shadow* | Swap reference adapters for owner-signed TMS/SMMS/TDMS/COA/BDMS endpoints & credentials. | Calibrate objective weights & solve budgets with railway operations on authorized corridor data. | Integrate railway OIDC IdP, division/corridor claims, and production PostgreSQL/secret store. | Complete UAT with railway planners and close UX/localization discrepancies. | Load owner-signed `approved/` policy bundle, deploy to railway-approved environment, execute shadow run & go-live signoff. | **Gate 5:** UAT Signoff.<br>**Gate 6:** Shadow Exit & Go-Live. |

> **Why Member 3 is NOT a bottleneck in this sequence:**
> 1. **Days 3–5:** M3 freezes `openapi.yaml` early so M4 decouples immediately via Prism.
> 2. **Days 6–10:** M3 focuses strictly on the **Wave A Spine** (migrations `V001`–`V006` + core controllers/job loop), deferring Wave B hardening (`V007` triggers, What-If/Compare, Export, Outbox, Telemetry) to Days 13–17 while M5 carries all Docker, CI, observability, and E2E QA weight.

---

## 4. Exclusive File Ownership Matrix (`CODEOWNERS`)

Every path has **one direct owner**. Editing a file outside your allowlist in a feature branch is **forbidden** — use the Contract Change Request (CCR) protocol in Section 5 instead.

| Member | Role | Exclusively Owned Paths (Direct Edit Allowed) | Strictly Forbidden Paths |
|---|---|---|---|
| **Member 1** | Domain Contracts & Source Ingestion | `backend/contracts/**`<br>`backend/ingestion/**`<br>`contracts/domain/**`<br>`data/test-fixtures/**`<br>`docs/data-dictionary.md`<br>`docs/source-mapping.md` | `backend/pom.xml`, `backend/optimizer/**`, `backend/service/**`, `backend/assurance/**`, `contracts/api/**`, `contracts/policy/**`, `frontend/**`, `infra/**`, `.github/**` |
| **Member 2** | CP-SAT Optimization Engine | `backend/optimizer/**`<br>`docs/optimization-model.md`<br>`qa/optimizer-benchmarks/**` | `backend/pom.xml`, `backend/contracts/**`, `backend/ingestion/**`, `backend/service/**`, `backend/assurance/**`, `contracts/**`, `frontend/**`, `infra/**` |
| **Member 3** | Spring Boot Service, Persistence & API | `README.md`, `AGENTS.md`, `CODEOWNERS`, `.editorconfig`, `.gitignore`, `.gitattributes`<br>`backend/pom.xml`<br>`backend/service/**`<br>`contracts/api/**`<br>`docs/01_*`, `docs/02_*`, `docs/03_*`, `docs/api-contract.md` | `backend/contracts/**`, `backend/ingestion/**`, `backend/optimizer/**`, `backend/assurance/**`, `contracts/domain/**`, `contracts/policy/**`, `frontend/**`, `qa/**`, `infra/**`, `.github/**` |
| **Member 4** | Planner Web Application | `frontend/**` *(except manual edits inside `frontend/src/api/generated/**` — regenerate via script only)* | Everything outside `frontend/**` (`backend/**`, `contracts/**`, `data/**`, `qa/**`, `infra/**`, `.github/**`) |
| **Member 5** | Independent Assurance, Policy, QA & Infra | `contracts/policy/policy.schema.json`<br>`backend/assurance/**`<br>`qa/contracts/**`, `qa/integration/**`, `qa/security/**`, `qa/performance/**`<br>`infra/**`, `.github/workflows/**`<br>`docs/safety-assurance.md`, `docs/operations-runbook.md`, `docs/release-checklist.md` | `backend/pom.xml`, `backend/contracts/**`, `backend/ingestion/**`, `backend/optimizer/**`, `backend/service/**`, `contracts/domain/**`, `contracts/api/**`, `frontend/**`, `qa/optimizer-benchmarks/**` |

---

## 5. Git Workflow & Zero-Collision Protocols

### 5.1 Branching & Commit Rules

- **`main`** is protected: no direct pushes, linear history (squash-merge or rebase-merge), minimum 1 CODEOWNER review, all CI checks green (compile, unit tests, ArchUnit, OpenAPI drift, Spotless, secret scan).
- **Branch naming** (role + feature, zero personal names):
  - `feat/m1-tms-adapter`, `feat/m2-cpsat-coupling`, `feat/m3-skip-locked-jobs`, `feat/m4-corridor-timeline`, `feat/m5-independent-validator`
  - Contract changes use prefix `contract/ccr-<number>-<short-name>`.
- **Commit format** (Conventional Commits with module scope):
  - `feat(optimizer): add OHE elementary section power-block coupling`
  - `fix(service): enforce lease_version fencing on job completion`
  - `test(assurance): add adversarial shadow-block spatial clearance scenario`
- **Small PR Rule:** Target 1–2 day PRs (<500 lines of hand-written code) strictly inside your own path allowlist. Merge to `main` daily once tests pass so branches never drift by weeks.

### 5.2 Contract Change Request (CCR) Protocol

After Gate 1 (`v0.1.0-contracts`), any change to a shared contract (`backend/contracts/**`, `contracts/domain/**`, `contracts/policy/policy.schema.json`, `contracts/api/openapi.yaml`, or `backend/pom.xml`) **MUST** follow this exact 4-step sequence:

1. **Propose (Issue/PR comment):** Requesting member opens a short CCR issue specifying the exact field/route/dependency needed, why, and which consumers are impacted.
2. **Owner Implements & Tags:** Only the contract owner (`M1` for domain/Java contracts, `M3` for OpenAPI & parent POM, `M5` for `policy.schema.json`) opens a dedicated `contract/ccr-*` PR. Never mix contract changes into a large feature PR.
3. **Consumer Signoff:** Affected owners review and approve the CCR PR (and M1 updates `data/test-fixtures/` if domain fields changed; M4 runs `npm run generate:api` in the follow-up sync PR or same sequence).
4. **Fast Merge & Team Rebase:** CCR PR merges to `main` immediately; all affected members run `git fetch origin && git rebase origin/main` before starting their next AI session.

> **Hard Rule:** Never run two concurrent AI sessions that edit `backend/pom.xml`, `backend/contracts/`, `contracts/api/openapi.yaml`, `contracts/policy/policy.schema.json`, or `frontend/package-lock.json`.

---

## 6. AI-Assisted Development Playbook (Mandatory for All 5 Members)

AI coding tools dramatically accelerate implementation **only when strictly bounded**. Every team member must follow this exact 5-step workflow for every AI coding session:

### 6.1 The 5-Step Safe AI Session Loop

1. **Sync First:** Pull latest `main` and cut/rebase your feature branch (`git status` must be clean).
2. **Load Context & Scope Lock:** Ensure the AI tool reads [AGENTS.md](../AGENTS.md) plus your exact **Member AI Prompt Template** (Section 7) and the exact task ticket. Explicitly pass the current contract files (read-only) and your **exclusive editable path list**.
3. **Generate Incrementally:** Ask the AI to implement **one cohesive sub-task** (e.g., one adapter, one constraint builder, one controller + use case, one React view) along with its unit/contract tests — never ask AI to "generate the whole module" in one shot.
4. **Verify Locally Before Reviewing:** Run your module verification command (e.g., `./mvnw -pl backend/optimizer test` or `npm run lint && npm test`). Never trust AI-claimed test results; inspect actual terminal output.
5. **Diff Allowlist Audit (Mandatory Before Commit):** Run `git diff --name-only origin/main` and confirm **100% of modified files are inside your owned paths**. Immediately revert (`git checkout -- <file>`) any stray edit the AI made to `backend/pom.xml`, another module, or generated files!

### 6.2 Top 7 AI Hallucination Traps (Must Catch During Review)

| Trap | What AI Commonly Hallucinates | Correct Project Standard |
|---|---|---|
| **1. Jackson 2 vs Jackson 3** | `com.fasterxml.jackson.databind.ObjectMapper` | Spring Boot `4.2.0` uses **Jackson 3 (`3.1.8`)**: `tools.jackson.core:jackson-databind` + `JsonMapper` (`com.fasterxml.jackson.annotation.*` remains for annotations). |
| **2. Spring Boot 4 Flyway** | Adds only `flyway-core` expecting auto-run | Must use `spring-boot-starter-flyway` + `flyway-database-postgresql` (Flyway `12.11.0`). |
| **3. Spring Boot 4 Test & HTTP** | `@MockBean`, `@SpyBean`, `RestTemplate` | Use `@MockitoBean`, `@MockitoSpyBean`, `RestClient`, `RestTestClient`, Testcontainers `2.0.5`. |
| **4. OR-Tools & Java 25 JNI** | Loads JNI globally, forgets fat-JAR unpack, or omits Java 25 native flag | Load JNI strictly in `solve-worker` profile; keep `<requiresUnpack>` in `backend/service/pom.xml`; pass `--enable-native-access=ALL-UNNAMED` to `solve-worker` JVM and optimizer Surefire tests. |
| **5. OR-Tools Cancel & Core** | Uses `Thread.interrupt()` to cancel or runs `solveWithAssumptions()` with multi-workers | Cancel via external thread calling `CpSolver.stopSearch()`; infeasible core requires `num_search_workers = 1`. |
| **6. Invented Safety Numbers** | Hardcodes "15 min buffer" or "max 3 blocks" inside Java solver/validator code | Read every rule threshold from `PolicyCatalogue` DTO; never embed magic railway constants in code. |
| **7. Security & Data Hygiene** | Puts mock bypass auth in default profile, adds client-only role checks, or pastes real data | Annotate dev auth/adapters `@Profile("!prod")`; enforce RBAC + Separation of Duties on server; use sanitized fixtures only. |

---

## 7. Member-by-Member Implementation Workbooks

---

### Member 1 — Domain Contracts & Source Ingestion

- **Core Mission:** Own the single canonical railway data model, deterministic hashing, sanitized fixture suite, and five isolated source adapters (TMS, SMMS, TDMS, COA, BDMS) with idempotent reconciliation and quarantine diagnostics.
- **Owned Paths:** `backend/contracts/**`, `backend/ingestion/**`, `contracts/domain/**`, `data/test-fixtures/**`, `docs/data-dictionary.md`, `docs/source-mapping.md`.
- **Forbidden Paths:** `backend/pom.xml`, `backend/optimizer/**`, `backend/service/**`, `backend/assurance/**`, `contracts/api/**`, `contracts/policy/**`, `frontend/**`, `infra/**`, `.github/**`.

#### Sequenced Tasks

- **Phase 0 (Days 1–2):**
  1. Author `docs/data-dictionary.md` defining units (epoch minutes, chainage meters, UTC `Instant` + `sourceTimezone`), dual topology (`CorridorSection` + `OheElementarySection`), `ProtectionRequirement`, and `WorkCompatibilityProfile`.
  2. Author `docs/source-mapping.md` template documenting field mappings and open railway-owner blockers for TMS, SMMS, TDMS, COA, and BDMS.
- **Phase 1 (Days 3–5 — Unlocks M2, M3, M5):**
  3. Author JSON Schemas v1 in `contracts/domain/` for all canonical entities (`maintenance_task`, `asset`, `corridor_section`, `ohe_elementary_section`, `train_movement`, `freight_forecast`, `existing_block`, `planning_snapshot`, `plan_candidate`, `validation_report`).
  4. Implement pure Java 25 records, enums, `TimeUnitConverter`, `CanonicalHash` (SHA-256 over Jackson 3 canonical JSON), policy DTOs (mirroring M5's `contracts/policy/policy.schema.json`), and port interfaces (`SourceAdapter`, `PlanningEngine`, `IndependentPlanValidator`, `PlanUseCases`, `HandoffAdapter`, `PolicyCatalogueProvider`) in `backend/contracts/`.
  5. Build sanitized fictional fixtures in `data/test-fixtures/`: `baseline-corridor-weekly/`, `baseline-corridor-monthly/`, `adversarial-conflicts/` (OHE/S&T/spatial clashes), `infeasible-overload/`, and `data-quality-edge-cases/` (stale, duplicate, missing location, out-of-order).
- **Phase 2 Wave A (Days 6–10 — Pure Parallel):**
  6. Implement `backend/ingestion/` core orchestration (`ImportOrchestrator`, `QuarantineEvaluator`, `CrosswalkResolver`, `DualTopologyMapper`, `FreshnessEvaluator`).
  7. Implement five source-specific mapper/adapter packages (`source/tms`, `source/smms`, `source/tdms`, `source/coa`, `source/bdms`) plus `@Profile("!prod")` reference JSON/CSV adapters in `reference/` backed by `data/test-fixtures/`.
  8. Write unit tests verifying idempotent replay (zero duplicate canonical outputs), quarantine on missing protection/location, and deterministic `CanonicalHash`.
- **Phase 3 Wave B (Days 11–17 — Wire & Harden):**
  9. Support M3 wiring `SourceAdapter` beans into `ingest-worker` for Gate 3.
  10. Harden `RevisionReconciler` for reopened defects, cancelled tasks, late arrivals, out-of-order source revisions, effective-dated crosswalk updates, and source freshness SLA evaluation.
- **Phase 4–5 (Days 18+):**
  11. Close integration defects; during Phase 5 railway onboarding, plug owner-approved live endpoints/auth protocols behind the existing 5 `SourceAdapter` implementations.

- **Local Verification:** `./mvnw -pl backend/contracts,backend/ingestion verify`
- **Definition of Done:** Zero Spring/JPA/OR-Tools dependencies in `backend/contracts`; all 5 source adapters replay-safe with row-level quarantine and SHA-256 provenance; fixtures cover every happy and adversarial scenario; no test fixture can activate in `prod`.

#### Ready-to-Use AI Prompt Template (Member 1)
```text
You are working as Member 1 (Domain Contracts & Source Ingestion) on SIH26027.
Read AGENTS.md and docs/02_SIH26027_System_and_Codebase_Architecture.md first.

ALLOWED WRITE PATHS ONLY:
- backend/contracts/**
- backend/ingestion/**
- contracts/domain/**
- data/test-fixtures/**
- docs/data-dictionary.md
- docs/source-mapping.md

STRICTLY FORBIDDEN: Do NOT create or modify any file outside the allowed list (never touch backend/pom.xml, optimizer, service, assurance, openapi.yaml, policy.schema.json, or frontend).

TECHNICAL CONSTRAINTS:
- Java 25 LTS records (`--release 25`), JSpecify 1.0.1 nullability, Jackson 3 (tools.jackson.core:jackson-databind for mapper, com.fasterxml.jackson.annotation.* for annotations).
- backend/contracts MUST remain pure Java with ZERO Spring, JPA, or OR-Tools imports.
- Model Indian Railways dual topology (CorridorSection + OheElementarySection) and ProtectionRequirement (Traffic Block, 25kV Power Block, S&T Disconnection, WorkCompatibilityProfile).
- Missing safety-critical or location fields MUST quarantine the row; never silently default.
- Reference fixture adapters MUST live under reference/ and never register in the prod profile.
- Do not invent real railway endpoints, credentials, or staff PII. Report missing external specs as explicit TODO blockers in docs/source-mapping.md.

CURRENT TASK: <Insert specific Phase/Task number and acceptance criteria>
Run `./mvnw -pl backend/contracts,backend/ingestion verify` and show modified file paths before finishing.
```

---

### Member 2 — Java CP-SAT Optimizer & Prioritization Engine

- **Core Mission:** Build the deterministic, bounded Java OR-Tools CP-SAT scheduling engine handling cross-department work bundling, dual topology (track + OHE + S&T), lexicographic objectives, external cancellation, infeasible-core diagnostics, and matched baseline evaluation.
- **Owned Paths:** `backend/optimizer/**`, `docs/optimization-model.md`, `qa/optimizer-benchmarks/**`.
- **Forbidden Paths:** `backend/pom.xml`, `backend/contracts/**`, `backend/ingestion/**`, `backend/service/**`, `backend/assurance/**`, `contracts/**`, `frontend/**`, `infra/**`.

#### Sequenced Tasks

- **Phase 0 (Days 1–2):**
  1. Verify `com.google.ortools:ortools-java:9.15.6755` JNI native loading on local OS and inside Linux Docker; draft variable/constraint formulation in `docs/optimization-model.md`.
- **Phase 1 (Days 3–5):**
  2. Review M1's `backend/contracts` and M5's `policy.schema.json` to ensure all solver inputs (integer epoch minutes, chainage meters, OHE/S&T couplings, compatibility rules, crew/machine calendars) are clean without needing solver-private extensions.
  3. Build an offline test harness in `backend/optimizer/src/test/` reading M1's `data/test-fixtures/` + M5's reference policy JSON directly.
- **Phase 2 Wave A (Days 6–10 — Pure Parallel):**
  4. Implement `NativeLoader` (idempotent JNI bootstrap callable only from `solve-worker` or tests) and `CandidateWindowBuilder` (pruning windows blocked by timetable trains, existing BDMS blocks, or calendar blackouts, recording explicit pruning facts).
  5. Implement `IntervalModelBuilder`, `DualTopologyConstraintBuilder`, `CouplingBuilder`, and `WorkCompatibilityResolver`:
     - Optional intervals per eligible task/window;
     - Track/line `NoOverlap` + spatial chainage clearance;
     - Linked OHE Elementary Section power-block intervals + energization/de-energization buffers;
     - Linked S&T Disconnection intervals + reconnection buffers;
     - Work compatibility matrix & shadow-block co-scheduling rules;
     - `Cumulative` crew, track-machine, and tower-wagon capacity constraints + precedence dependencies.
  6. Implement `LexicographicObjectiveRunner` & `PriorityScorer` honoring strict stage ordering from `PolicyCatalogue` and persisting per-stage status/bounds (`OPTIMAL` only if all stages proved optimal; `FEASIBLE` for time-limited incumbents).
  7. Implement `CpSatPlanningEngine` (`PlanningEngine` port) and `AssignmentEvidenceBuilder` (never fabricates unassigned prose).
- **Phase 3 Wave B (Days 11–17 — Wire & Harden):**
  8. Support M3 wiring `CpSatPlanningEngine` into `solve-worker` for Gate 3.
  9. Implement `CancellationBridge` exposing a thread-safe cancel handle that triggers `CpSolver.stopSearch()` from M3's heartbeat monitor thread.
  10. Implement `InfeasibleCoreAnalyzer`: when primary multi-worker solve returns `INFEASIBLE` and budget remains, execute a bounded **`num_search_workers = 1`** pass using `solveWithAssumptions()` + `sufficientAssumptionsForInfeasibility()` to emit verified conflict IDs (fallback `UNKNOWN`).
  11. Implement `CurrentProcessBaselineEvaluator` (siloed department-first baseline over identical snapshot/policy/hard rules for matched comparison) and build weekly/monthly scale benchmarks in `qa/optimizer-benchmarks/`.
- **Phase 4–5 (Days 18+):**
  12. Document solver memory/wall-time profiles in `docs/optimization-model.md`, verify fat-JAR `<requiresUnpack>` behavior with M3/M5, and tune budgets on authorized data in Phase 5.

- **Local Verification:** `./mvnw -pl backend/optimizer verify`
- **Definition of Done:** Zero Spring/JPA/service/assurance imports; every policy value read dynamically from `PolicyCatalogue`; all 5 solver outcomes (`OPTIMAL`, `FEASIBLE`, `INFEASIBLE`, `MODEL_INVALID`, `UNKNOWN`) + cancellation tested; every generated candidate passes M5's independent validator; weekly & monthly benchmarks documented.

#### Ready-to-Use AI Prompt Template (Member 2)
```text
You are working as Member 2 (Java CP-SAT Optimizer) on SIH26027.
Read AGENTS.md and docs/02_SIH26027_System_and_Codebase_Architecture.md first.

ALLOWED WRITE PATHS ONLY:
- backend/optimizer/**
- docs/optimization-model.md
- qa/optimizer-benchmarks/**

STRICTLY FORBIDDEN: Do NOT create or modify any file outside the allowed list (never touch backend/pom.xml, contracts, ingestion, service, assurance, policy values, or frontend).

TECHNICAL CONSTRAINTS:
- Java 25 LTS (`--release 25`) + Google OR-Tools CP-SAT Java (com.google.ortools:ortools-java:9.15.6755). Configure Surefire argLine with --enable-native-access=ALL-UNNAMED for JNI tests.
- ZERO Spring, JPA, HTTP, or assurance imports inside backend/optimizer.
- Read ALL hard-rule thresholds, buffers, compatibility rules, and objective order from PolicyCatalogue DTOs. NEVER hardcode railway safety constants.
- Use integer epoch minutes via contracts.TimeUnitConverter; reject domain overflows explicitly.
- External cancellation MUST use CpSolver.stopSearch() from a separate thread, never Thread.interrupt().
- Infeasible-core extraction via solveWithAssumptions() MUST set num_search_workers = 1 on a bounded secondary diagnostic pass.
- Report OPTIMAL ONLY when optimality is proven across all stages; report time-limited incumbents as FEASIBLE with bounds; report UNKNOWN when unassigned cause cannot be proven.

CURRENT TASK: <Insert specific Phase/Task number and acceptance criteria>
Run `./mvnw -pl backend/optimizer verify` and show modified file paths before finishing.
```

---

### Member 3 — Spring Boot Core Service, Persistence & API Contract

- **Core Mission:** Own the repository foundation, parent Maven BOM, OpenAPI `/api/v1` contract, Spring Boot `4.2.0` service runtime (`api`, `ingest-worker`, `solve-worker`), PostgreSQL 18 schema & migrations, race-free job orchestration, security/SoD, and integration spine.
- **Owned Paths:** `README.md`, `AGENTS.md`, `CODEOWNERS`, `.editorconfig`, `.gitignore`, `.gitattributes`, `backend/pom.xml`, `backend/service/**`, `contracts/api/**`, `docs/01_*`, `docs/02_*`, `docs/03_*`, `docs/api-contract.md`.
- **Forbidden Paths:** `backend/contracts/**`, `backend/ingestion/**`, `backend/optimizer/**`, `backend/assurance/**`, `contracts/domain/**`, `contracts/policy/**`, `frontend/**`, `qa/**`, `infra/**`, `.github/**`.

#### Sequenced Tasks

- **Phase 0 (Days 1–2 — Unlocks Whole Team):**
  1. Bootstrap Maven multi-module reactor (`backend/pom.xml`) with Java 25 LTS (`--release 25`), Spring Boot `4.2.0`, pre-populated `<dependencyManagement>` BOM (Jackson 3 `3.1.8`, `spring-boot-starter-flyway` + `flyway-database-postgresql` `12.11.0`, `ortools-java:9.15.6755` + OS native classifiers, Testcontainers `2.0.5`, ArchUnit `1.5.1`, JSpecify `1.0.1`, NetworkNT `json-schema-validator:3.0.9`, Maven Enforcer `3.7.0`, Spotless `3.12.0`), `<requiresUnpack>` for OR-Tools in `backend/service/pom.xml`, and `CODEOWNERS`.
  2. Create stub `pom.xml` files and base package placeholders for all 5 backend modules so `./mvnw test` succeeds immediately.
- **Phase 1 (Days 3–5 — Unlocks Member 4):**
  3. Freeze complete OpenAPI 3.1 contract (`contracts/api/openapi.yaml`) and error catalogue (`contracts/api/errors.yaml`) covering all endpoints in Architecture Section 7 (including `POST /planning-snapshots`, `POST /plan-jobs/{id}/cancel`, `GET /plans/compare`, `GET /corridors`, `GET /policies`, `GET /import-jobs/{id}/quarantine`, `POST /mappings/resolve`) with rich realistic examples for Prism mock server.
  4. Author `docs/api-contract.md` documenting idempotency keys, pagination, ETags, `Retry-After`, and error shapes.
- **Phase 2 Wave A (Days 6–10 — Core Spine for Gate 2 & Gate 3):**
  5. Write Flyway migrations `V001`–`V006` (source/mapping/quarantine, snapshots, jobs/plans/revisions, validations/reviews, audit/idempotency/outbox, partial `SKIP LOCKED` indexes).
  6. Implement persistence entities, explicit contract<->entity mappers, and repositories including `SkipLockedJobClaimer` (`FOR UPDATE SKIP LOCKED` + `lease_version` fencing).
  7. Implement role-split Spring configuration (`application.yml`, `application-api.yml`, `application-ingest-worker.yml`, `application-solve-worker.yml`, `application-prod.yml`) so `api` never starts workers or loads OR-Tools JNI.
  8. Implement Wave A use cases & REST controllers (Corridors, Policies, Import Jobs + Quarantine + Mapping Resolution, Snapshot Freeze, Plan Job Create/Poll/Cancel, Plan & Revision Read/Edit, Reviews) + `@Profile("!prod")` Dev OIDC auth adapter + Global `ProblemDetail` exception handler.
- **Phase 3 Wave B (Days 11–17 — Vertical Slice Wiring + Hardening):**
  9. **Days 11–12 (Gate 3 Lead):** Wire M1 `SourceAdapter`s, M2 `PlanningEngine`, and M5 `IndependentPlanValidator` into `service`; verify full end-to-end flow with M4's React app.
  10. **Days 13–17 (Wave B Hardening):**
      - Add `V007__enforce_append_only_triggers.sql` preventing DB mutation of snapshots, revisions, reviews, and audit logs.
      - Implement `StartupSafetyGuard` (aborts `prod` boot if reference policy, test fixtures, or dev auth are active).
      - Implement full `SeparationOfDutiesGuard`, OIDC scope authorization, What-If scenario derivation + `GET /api/v1/plans/compare`, `ReviewPacketExporter` (`csv`/`json` with non-prod watermark outside `prod`), `TransactionalOutboxWriter` + disabled `HandoffDispatcher` (`503 HANDOFF_DISABLED`), `CorrelationIdFilter`, redacted JSON logging, and split liveness/readiness/source-health endpoints.
      - Add `service` unit + `@SpringBootTest` / Testcontainers tests verifying lease recovery, zombie-worker fencing, idempotency replay, and SoD denial.

- **Local Verification:** `./mvnw -pl backend/service verify`
- **Definition of Done:** Fresh PostgreSQL DB migrates cleanly (`V001`–`V007`); all `/api/v1` endpoints conform to `openapi.yaml`; `api` never loads OR-Tools JNI; worker crashes recover safely without duplicate writes; `prod` fails closed on non-production config; controllers contain zero business/solver/persistence leaks.

#### Ready-to-Use AI Prompt Template (Member 3)
```text
You are working as Member 3 (Spring Boot Service, Persistence & API Contract) on SIH26027.
Read AGENTS.md and docs/02_SIH26027_System_and_Codebase_Architecture.md first.

ALLOWED WRITE PATHS ONLY:
- backend/pom.xml
- backend/service/**
- contracts/api/**
- docs/api-contract.md
- README.md, AGENTS.md, CODEOWNERS, .editorconfig, .gitignore, .gitattributes

STRICTLY FORBIDDEN: Do NOT modify backend/contracts, backend/ingestion, backend/optimizer, backend/assurance, contracts/domain, contracts/policy, frontend, qa, infra, or .github.

TECHNICAL CONSTRAINTS (CRITICAL — JAVA 25 LTS & SPRING BOOT 4.2.0):
- Java 25 LTS (`--release 25`) + Spring Boot 4.2.0 (Spring Framework 7.1.x, Jakarta EE 11).
- Use Jackson 3 (tools.jackson.core:jackson-databind + JsonMapper; com.fasterxml.jackson.annotation.* for annotations).
- Explicitly declare spring-boot-starter-flyway + flyway-database-postgresql (Flyway 12.11.0).
- Use RestClient / RestTestClient (NOT RestTemplate) and @MockitoBean / @MockitoSpyBean (NOT @MockBean).
- Keep <requiresUnpack> for ortools-java and native artifacts in backend/service/pom.xml; gate OR-Tools JNI strictly to @Profile("solve-worker") and pass --enable-native-access=ALL-UNNAMED only on solve-worker runtime.
- Controllers (api/rest) MUST call only application use cases; NEVER import persistence repositories, optimizer internals, or assurance rules in controllers.
- Use PostgreSQL SELECT ... FOR UPDATE SKIP LOCKED + lease_version fencing for workers; never run solves inside HTTP threads or open DB transactions.
- Enforce role, corridor/dept scope, and separation of duties server-side. Keep handoff disabled (503 HANDOFF_DISABLED) unless explicitly enabled.

CURRENT TASK: <Insert specific Phase/Task number and acceptance criteria>
Run `./mvnw -pl backend/service verify` and show modified file paths before finishing.
```

---

### Member 4 — Planner Web Application (`frontend/`)

- **Core Mission:** Build an operational, keyboard-accessible React + TypeScript workspace enabling Data Stewards, Department/Corridor Planners, Approvers, and Auditors to manage imports, run weekly/monthly/what-if solves, visualize multi-department corridor timelines with OHE/S&T couplings, inspect evidence, compare plans, and complete governed reviews/exports.
- **Owned Paths:** `frontend/**` *(never hand-edit `frontend/src/api/generated/**` — regenerate from `contracts/api/openapi.yaml`)*.
- **Forbidden Paths:** Everything outside `frontend/**`.

#### Sequenced Tasks

- **Phase 0 (Days 1–2):**
  1. Initialize React `19.3.1` + TypeScript `7.0.2` + Vite `8.4.1` project in `frontend/`, configure strict TypeScript, ESLint `10.15.0`, Prettier, Vitest `5.1.2`, Playwright `1.65.2`, design tokens (high-contrast railway operations theme), and `package.json` script `generate:api` using `openapi-typescript: 7.13.0` + `openapi-fetch: 0.17.0`.
  2. Build app shell, role-aware navigation, persistent `NonProdReferenceBanner` (triggered automatically whenever response header `X-BlockPlanner-Mode: NON_PRODUCTION_REFERENCE` is present), and OIDC auth client wiring to local Mock OIDC.
- **Phase 1 (Day 5 — Immediately After Gate 1):**
  3. Run `npm run generate:api` against frozen `contracts/api/openapi.yaml`; build typed `src/api/client.ts` wrapper (`openapi-fetch`) handling bearer tokens, `Idempotency-Key` generation, `Retry-After` polling, and RFC 9457 `ProblemDetail` error mapping.
  4. Verify frontend boots cleanly against M5's Prism OpenAPI mock server (`http://localhost:4010`).
- **Phase 2 Wave A (Days 6–10 — Pure Parallel Against Prism Mock):**
  5. **Import & Data Stewardship Workspace (`features/imports/`):** Source freshness cards (TMS/SMMS/TDMS/COA/BDMS), trigger import button, job status polling, quarantined-rows table with error details, and external-to-canonical ID mapping resolution modal.
  6. **Snapshot & Planning Request Flow (`features/planning/`):** Corridor selector, weekly/monthly horizon picker, policy version selector (displaying `APPROVED` vs `REFERENCE_UNAPPROVED` badge), snapshot freeze confirmation + SHA-256 lineage view, solve job submission & live progress/cancel bar.
  7. **Corridor Timeline & Department Backlog (`features/plans/`):** Interactive multi-track time-space corridor timeline (explicit `Asia/Kolkata` + UTC toggle, km chainage axis, Engineering/S&T/TRD color+pattern coding, bundled/shadow block grouping, OHE Elementary Section power-block & S&T disconnection overlays, COA train paths, existing BDMS blocks, filterable assigned/unassigned backlog).
- **Phase 3 Wave B (Days 11–17 — Live Integration & Full UX):**
  8. **Days 11–12:** Switch `VITE_API_BASE_URL` from Prism (`:4010`) to live Spring Boot API (`:8080`); verify end-to-end Gate 3 vertical slice.
  9. **Days 13–17:**
     - **Explainability & Evidence Drawer:** Priority factor breakdown, applied policy rule IDs, solver status & optimality gap/bounds, verified unassigned-task reason codes (`UNKNOWN` shown honestly), and matched baseline metrics (`Baseline Unavailable` when absent).
     - **What-If Scenario & Side-by-Side Comparison View:** Clone snapshot with bounded overrides, compare two revisions across asset availability, occupation minutes, scheduled counts, and train impact.
     - **Revision, Validation & Approval Workspace (`features/reviews/`):** Propose manual task shift/unassign creating new revision, prominent validation report banner (hard-disabling Approve/Export on failed/stale validation or creator self-approval), revision lineage history, auditable `CSV`/`JSON` packet download, and disabled handoff indicator.
     - **Resilience & Accessibility:** Complete loading, empty, 403 denied, stale source, `INFEASIBLE`, `UNKNOWN`/timeout, and retry UX states; WCAG 2.1 AA keyboard navigation & contrast checks.
- **Phase 4 (Days 18–20):**
  10. Complete Vitest component tests and Playwright E2E scenarios covering Data Steward, Corridor Planner, and Approver journeys; ensure zero OpenAPI drift.

- **Local Verification:** `cd frontend && npm run generate:api && npm run lint && npm run typecheck && npm test`
- **Definition of Done:** 100% of API calls use generated OpenAPI client; zero scheduling, priority, policy, or authorization logic duplicated in TypeScript; stale/failed/non-prod warnings impossible to hide; WCAG 2.1 AA keyboard navigation verified.

#### Ready-to-Use AI Prompt Template (Member 4)
```text
You are working as Member 4 (Planner Web Application) on SIH26027.
Read AGENTS.md, docs/02_SIH26027_System_and_Codebase_Architecture.md, and contracts/api/openapi.yaml (read-only) first.

ALLOWED WRITE PATHS ONLY:
- frontend/**

STRICTLY FORBIDDEN:
- NEVER modify any file outside frontend/** (no backend, contracts, data, qa, or infra changes).
- NEVER hand-edit frontend/src/api/generated/** — always regenerate from contracts/api/openapi.yaml via `npm run generate:api`.

TECHNICAL & UX CONSTRAINTS:
- React 19.3.1 + TypeScript 7.0.2 (strict) + Vite 8.4.1 + openapi-typescript 7.13.0 / openapi-fetch 0.17.0.
- Keep ALL scheduling, constraint validation, prioritization, and authorization enforcement on the server. UI disabling of Approve/Export is a UX aid only and must reflect server flags.
- Always surface X-BlockPlanner-Mode non-production banner when active, explicit timezone (IST/UTC), km chainage, units, solver status (OPTIMAL vs FEASIBLE vs INFEASIBLE vs UNKNOWN), and Baseline Unavailable when absent.
- Handle loading, empty, 403, stale source, partial quarantine, solver timeout, infeasible, and network retry states cleanly.
- Meet WCAG 2.1 AA keyboard navigation and color+pattern distinction (never rely on color alone for Engineering/S&T/TRD).

CURRENT TASK: <Insert specific Phase/Task number and acceptance criteria>
Run `npm run lint && npm run typecheck && npm test` inside frontend/ and show modified file paths before finishing.
```

---

### Member 5 — Independent Assurance, Policy Catalogue, QA & Release Engineering

- **Core Mission:** Own the policy schema & versioned policy bundles, build the completely independent hard-rule validator (zero optimizer code sharing), enforce architecture boundaries via ArchUnit/Maven Enforcer, own local Docker infra, CI/CD pipelines, cross-module integration/security/performance verification, and production runbooks.
- **Owned Paths:** `contracts/policy/policy.schema.json`, `backend/assurance/**`, `qa/contracts/**`, `qa/integration/**`, `qa/security/**`, `qa/performance/**`, `infra/**`, `.github/workflows/**`, `docs/safety-assurance.md`, `docs/operations-runbook.md`, `docs/release-checklist.md`.
- **Forbidden Paths:** `backend/pom.xml`, `backend/contracts/**`, `backend/ingestion/**`, `backend/optimizer/**`, `backend/service/**`, `contracts/domain/**`, `contracts/api/**`, `frontend/**`, `qa/optimizer-benchmarks/**`.

#### Sequenced Tasks

- **Phase 0 (Days 1–2 — Unlocks Whole Team):**
  1. Create `infra/local/docker-compose.yml` launching PostgreSQL 18 (`postgres:18`, volume mounted at `/var/lib/postgresql`), Mock OIDC provider (seeded with all 6 roles), and Prism OpenAPI mock server (`:4010`).
  2. Create baseline `.github/workflows/`: `backend-ci.yml` (`./mvnw verify` + Spotless check), `frontend-ci.yml` (`lint`, `typecheck`, `test`, OpenAPI client drift check), `security-scan.yml` (dependency/secret scan).
- **Phase 1 (Day 3 — First Mover for Gate 1!):**
  3. Freeze `contracts/policy/policy.schema.json` defining policy metadata (`policy_id`, `version`, `tier: APPROVED|REFERENCE_UNAPPROVED`, `corridor_scope`, `effective_from`, `effective_to`, `approver_id`, `source_citations`, `content_sha256`), hard rule definitions (track overlap, spatial separation, OHE elementary section & de-energization buffers, S&T disconnection buffers, train clearance, work compatibility matrix, resource limits), and objective ordering.
  4. Author watermarked non-production reference policy bundle in `backend/assurance/src/main/resources/policies/reference/corridor-reference-v1.json` (citing public IRPWM/Operating Manuals, tagged `tier: REFERENCE_UNAPPROVED`).
  5. Wire JSON Schema & OpenAPI lint validation into CI.
- **Phase 2 Wave A (Days 6–10 — Pure Parallel):**
  6. Implement `SignedPolicyLoader` & `PolicyIntegrityVerifier` (validating schema, SHA-256 digest, effective dates, and rejecting `REFERENCE_UNAPPROVED` whenever `strictProductionMode=true`).
  7. Implement `DefaultIndependentPlanValidator` (`IndependentPlanValidator` port) using **completely independent deterministic interval/sweep/resource evaluators** over `PlanningSnapshot` + `PlanCandidate` + `PolicyCatalogue`. Zero imports from `optimizer`.
  8. Build **ArchUnit** boundary test suite in `qa/contracts/` enforcing:
     - `assurance` never depends on `optimizer`;
     - `contracts` never depends on Spring/JPA/OR-Tools;
     - `optimizer` never depends on Spring/JPA/service/assurance;
     - `service.api.rest` never depends on `persistence`/`optimizer`/`assurance.rules`.
  9. Write adversarial unit tests covering every hard-rule failure mode (subtle 1-minute overlap, missing OHE elementary section power block, missing S&T disconnection, incompatible heavy machine + tower wagon, violated spatial meters, expired policy, stale source, tampered hash).
- **Phase 3 Wave B (Days 11–17 — E2E QA, Security, Performance & Containers):**
  10. Validate Gate 3 live vertical slice with M3.
  11. Build cross-module Testcontainers E2E suite (`qa/integration/`) testing import -> quarantine -> mapping resolve -> snapshot -> solve -> independent validate -> manual invalid edit (blocked) -> manual valid edit (passed) -> SoD rejection -> approver signoff -> export packet hash check.
  12. Build security acceptance suite (`qa/security/`): unauthenticated 401, cross-corridor 403, self-approval 403, `prod` fail-fast boot failure on reference policy/fixtures/dev auth, secret-free log assertion.
  13. Build performance & crash-recovery suite (`qa/performance/`): concurrent job submission, worker kill mid-solve verifying lease expiry + fencing recovery, PostgreSQL backup/restore drill.
  14. Build multi-stage production `infra/container/Dockerfile` (Eclipse Temurin Java 25 LTS + unpacked OR-Tools natives + `--enable-native-access=ALL-UNNAMED` for `solve-worker` entrypoint, non-root user, read-only rootfs where possible), `infra/observability/` dashboards/alerts, and `.github/workflows/release.yml`.
- **Phase 4 (Days 18–20):**
  15. Finalize `docs/safety-assurance.md`, `docs/operations-runbook.md`, and `docs/release-checklist.md`; run full release gate verification.

- **Local Verification:** `./mvnw -pl backend/assurance,qa/contracts verify` and full suite `./mvnw verify`
- **Definition of Done:** ArchUnit proves zero dependency between `assurance` and `optimizer`; every adversarial scenario catches violations with exact rule IDs and evidence; CI blocks contract drift, boundary violations, and secret leaks; worker crash recovery, backup/restore, and `prod` fail-fast guard are verified by automated tests.

#### Ready-to-Use AI Prompt Template (Member 5)
```text
You are working as Member 5 (Independent Assurance, Policy Catalogue, QA & Release Engineering) on SIH26027.
Read AGENTS.md and docs/02_SIH26027_System_and_Codebase_Architecture.md first.

ALLOWED WRITE PATHS ONLY:
- contracts/policy/policy.schema.json
- backend/assurance/**
- qa/contracts/**, qa/integration/**, qa/security/**, qa/performance/**
- infra/**
- .github/workflows/**
- docs/safety-assurance.md, docs/operations-runbook.md, docs/release-checklist.md

STRICTLY FORBIDDEN: Do NOT modify backend/pom.xml, backend/contracts, backend/ingestion, backend/optimizer, backend/service, contracts/domain, contracts/api, frontend, or qa/optimizer-benchmarks (owned by Member 2).

TECHNICAL & SAFETY CONSTRAINTS:
- Java 25 LTS (`--release 25`) + Jackson 3 (tools.jackson.core:jackson-databind for mapper, com.fasterxml.jackson.annotation.* for annotations) + NetworkNT json-schema-validator 3.0.9 + ArchUnit 1.5.1.
- CRITICAL FIREWALL: backend/assurance MUST NEVER import any class from in.railways.blockplanner.optimizer.* or trust SolverStatus as proof of safety.
- Recompute all hard rules independently (track/chainage overlap, work compatibility, OHE elementary section power blocks & buffers, S&T disconnection & buffers, train clearance, existing BDMS blocks, resource calendars, dependencies, policy expiry, source freshness).
- Tag any non-production reference policy explicitly as tier=REFERENCE_UNAPPROVED; production verification MUST fail closed on unapproved or expired policies.
- Write ArchUnit tests in qa/contracts/ to enforce all module dependency rules automatically in CI.
- Keep external handoff disabled by default in all infra manifests.

CURRENT TASK: <Insert specific Phase/Task number and acceptance criteria>
Run `./mvnw -pl backend/assurance verify` (and relevant qa/ modules) and show modified file paths before finishing.
```

---

## 8. Daily Team Sync & Kickoff Meeting Checklist

### 8.1 First Kickoff Meeting (30 Minutes — Before Any Code Is Written)

1. Confirm member assignments (`Member 1` through `Member 5`) and add handles to `CODEOWNERS`.
2. Confirm GitHub branch protection on `main` (require PR, require CODEOWNER review, require all CI checks green, block force-push).
3. Verify every contributor has **Java 25 LTS** (Eclipse Temurin 25), **Node.js 26 LTS** (minimum `22.19+`), **Maven 3.9+**, and **Docker** installed locally.
4. Lock the target date for **Gate 0 (Day 2)**, **Gate 1 Contract Freeze (Day 5)**, **Gate 2 Independent Green (Day 10)**, and **Gate 3 Live Vertical Slice (Day 12)**.
5. Record open external railway-owner questions (live endpoints, corridor IDs, official rule values, hosting, OIDC IdP) in the project tracker — do **not** let them stall Phases 0–4 thanks to Two-Mode Reference Architecture.

### 8.2 Daily 10-Minute Async/Sync Standup Format

Each member posts 3 lines in team chat:
- **Merged / Done:** PR link + module test status
- **Today's Isolated Task:** Exact path scope
- **Contract / Blocker Alert:** Any CCR needed? (Tag contract owner immediately)

### 8.3 Pre-Merge PR Verification Checklist (All Members)

- [ ] `git diff --name-only origin/main` contains **only** files within my owned paths (or approved CCR).
- [ ] No hardcoded credentials, staff PII, live railway endpoints, or invented safety thresholds.
- [ ] Module unit/contract tests pass locally (`./mvnw -pl <module> verify` or `npm test`).
- [ ] ArchUnit, Spotless formatting, and OpenAPI drift checks pass in CI.
- [ ] Any Spring Boot 4 / Jackson 3 / OR-Tools rules from [AGENTS.md](../AGENTS.md) respected.
