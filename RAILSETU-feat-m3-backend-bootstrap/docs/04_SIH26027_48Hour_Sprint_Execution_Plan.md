# SIH26027 — 48-Hour (2-Day) Parallel Sprint Execution Plan

**Version:** 1.0  
**Target Window:** 48 Hours (Day 1 + Day 2)  
**Team Size:** 5 Contributors (`Member 1` through `Member 5`)  
**Purpose:** Compress the production architecture in [02_SIH26027_System_and_Codebase_Architecture.md](./02_SIH26027_System_and_Codebase_Architecture.md) into a realistic, zero-collision **2-day build** that finishes a complete, live, end-to-end system — preserving every safety and architectural strength while cutting multi-week enterprise overhead cleanly.

---

## 1. The 48-Hour Scope Contract (What We Build vs. What We Defer Cleanly)

Trying to build a 20-day enterprise rollout in 48 hours causes half-finished integration at Hour 44. Instead, build the **exact 5-module production skeleton** with **clean interfaces**, and simplify only the non-essential plumbing:

| Area | Build in 48 Hours (Must Work Live) | Defer Cleanly (Keep Interface Seam) |
|---|---|---|
| **Repo & Modules** | Exact 5 Maven modules (`contracts`, `ingestion`, `optimizer`, `assurance`, `service`) + `frontend/` + `qa/contracts` ArchUnit test. | Spotless formatting plugin, multi-stage prod Dockerfile, release CI workflows. |
| **Stack** | Java 25 LTS, Spring Boot `4.2.0` (Jackson 3), OR-Tools `9.15.6755`, PostgreSQL 18 (`docker-compose`), React `19.3.1` + Vite `8.4.1` + TypeScript `7.0.2`. | Separate `api` / `ingest-worker` / `solve-worker` container deployments (run single Spring Boot process with bounded async `ExecutorService` + DB `plan_jobs` table). |
| **Data Ingestion (M1)** | All 5 sources (`TMS`, `SMMS`, `TDMS`, `COA`, `BDMS`) loaded via `SourceAdapter` port from realistic sanitized JSON/CSV bundles (Weekly + Monthly + Conflict + Infeasible scenarios), quarantine of invalid rows, SHA-256 `CanonicalHash`. | Live CRIS HTTP/OAuth connectors, complex late-data backfill cursors. |
| **Optimizer (M2)** | Real CP-SAT model: `OptionalIntervalVar`, track `NoOverlap`, OHE Elementary Section + S&T Disconnection coupling, Shadow-Block compatibility, crew/machine `Cumulative`, train/BDMS clearance, staged objective, honest status, matched siloed baseline, `stopSearch()` cancel, single-worker `solveWithAssumptions()` infeasible core. | Multi-corridor distributed worker pools, predictive ML risk models. |
| **Database (M3)** | **1 single Flyway migration** (`V001__initial_schema.sql`) in PostgreSQL 18 covering imports, quarantine, snapshots, `plan_jobs`, immutable `plan_revisions`, `validation_runs`, `review_events`, `audit_events`. | 7 separate migrations, DB-level append-only triggers, `SKIP LOCKED` multi-pod lease fencing, Transactional Outbox worker (just return `503 HANDOFF_DISABLED`). |
| **Auth & Security (M3)** | `@Profile("!prod")` Role-Switcher header (`X-Actor-Role`, `X-Actor-Id`) behind clean `ActorContext` interface -> enforces RBAC + **Separation of Duties** (blocks creator self-approval) + `StartupSafetyGuard` (aborts `prod` profile if dev auth or `REFERENCE_UNAPPROVED` policy active). | Full Keycloak / live railway OIDC server configuration. |
| **API Surface (M3)** | **12 Core Endpoints** in `contracts/api/openapi.yaml` (Section 3 below) + Prism mock server on `:4010`. | Pagination cursors, ETags, rate limiting, external handoff delivery. |
| **Frontend (M4)** | 5 high-impact screens: (1) Source Health & Quarantine, (2) Snapshot & Weekly/Monthly/What-If Runner, (3) **Corridor Time-Space Timeline** (Engg/S&T/TRD + OHE/S&T overlays + trains), (4) Explainability & Baseline Comparison, (5) Live Manual Edit -> Validator Block/Pass -> Approval -> Audit Export. | Full Playwright E2E suite, multi-language localization, mobile responsive layouts. |
| **Assurance (M5)** | Full `DefaultIndependentPlanValidator` (zero imports from `optimizer`), `reference-policy-v1.json` (`tier = REFERENCE_UNAPPROVED`), **1 ArchUnit firewall test**, adversarial tests, and 1 end-to-end integration test. | SAST/container scans, load testing, Grafana/Prometheus dashboards, backup/restore drills. |

---

## 2. Visual 48-Hour Parallel Execution Timeline

```mermaid
flowchart LR
    H0["Hr 0-2: Bootstrap & Docker"] --> G0{"Gate 0 (Hr 2)"}
    G0 --> H2["Hr 2-5: Contract Freeze (M5 -> M1 -> M3)"]
    H2 --> G1{"Gate 1 (Hr 5): Tag v0.1.0-contracts"}
    G1 --> H5["Hr 5-16: Pure Parallel Core (All 5 Modules)"]
    H5 --> G2{"Gate 2 (Hr 16): All 5 Green"}
    G2 --> H16["Hr 16-20: Live Vertical Slice Wiring (M3 Lead)"]
    H16 --> G3{"Gate 3 (Hr 20): Live E2E Working"}
    G3 --> H20["Hr 20-34: Day 2 Polish (What-If, Revisions, Diff, Core)"]
    H20 --> G4{"Gate 4 (Hr 34): Feature Freeze"}
    G4 --> H34["Hr 34-42: Bug Bash & Clean Reset Test"]
    H34 --> H42["Hr 42-48: Demo Rehearsal & Backup Video"]
```

---

## 3. Trimmed 12-Endpoint API Contract (Freeze by Hour 5)

Member 3 freezes **only these 12 routes** in `contracts/api/openapi.yaml` at Hour 5 so Member 4 can immediately generate types and build on Prism (`:4010`):

| # | Endpoint | Purpose |
|---|---|---|
| 1 | `GET /api/v1/system/meta` | Returns runtime mode (`NON_PRODUCTION_REFERENCE`), available corridors, and policy versions (`tier`, expiry). |
| 2 | `POST /api/v1/imports/load-bundle` | Triggers ingestion of a named fixture bundle (`weekly-corridor`, `monthly-corridor`, `adversarial-conflicts`, `infeasible-overload`) across TMS/SMMS/TDMS/COA/BDMS. |
| 3 | `GET /api/v1/imports/status` | Returns per-source freshness, record counts, and list of quarantined rows with field errors. |
| 4 | `POST /api/v1/mappings/resolve` | Resolves a quarantined row's external-to-canonical ID mapping (Data Steward action). |
| 5 | `POST /api/v1/snapshots` | Freezes an immutable `PlanningSnapshot` for corridor + horizon (`WEEKLY|MONTHLY`) + policy version + optional `what_if_overrides`. |
| 6 | `POST /api/v1/plan-jobs` | Queues an asynchronous CP-SAT solve against `snapshot_id` (returns `202` + `job_id`). |
| 7 | `GET /api/v1/plan-jobs/{jobId}` | Polls solve status (`QUEUED`, `RUNNING`, `OPTIMAL`, `FEASIBLE`, `INFEASIBLE`, `UNKNOWN`, `CANCELLED`) + `plan_id` / `revision_number`. |
| 8 | `POST /api/v1/plan-jobs/{jobId}/cancel` | Signals `CpSolver.stopSearch()` on an active solve job. |
| 9 | `GET /api/v1/plans/{planId}/revisions/{rev}` | Returns full revision: assignments, bundled/shadow blocks, OHE/S&T couplings, COA trains, unassigned reasons, validation report, baseline metrics, lineage hashes. |
| 10 | `POST /api/v1/plans/{planId}/revisions` | Submits a manual schedule adjustment -> creates new immutable revision + runs `IndependentPlanValidator` immediately. |
| 11 | `GET /api/v1/plans/compare?left={idA}&right={idB}` | Compares two revisions or what-if scenarios side-by-side (availability %, occupation minutes, train impact, tasks scheduled). |
| 12 | `POST /api/v1/plans/{planId}/reviews` + `GET /api/v1/plans/{planId}/export` + `POST /api/v1/plans/{planId}/handoff` | Role-checked `APPROVE`/`REJECT` (enforces `ValidationStatus.PASSED` + Separation of Duties), auditable `JSON`/`CSV` packet download, and `503 HANDOFF_DISABLED`. |

---

## 4. Hour-by-Hour Parallel Schedule (Who Does What at Every Hour)

### Block 1 — Hours 0 to 2: Repo Bootstrap (Gate 0 at Hour 2)

| Member | Exact 2-Hour Deliverable |
|---|---|
| **M3 (Lead)** | Initialize Git repo, `./mvnw`, parent `backend/pom.xml` (Java 25, Spring Boot `4.2.0`, Jackson 3, `spring-boot-starter-flyway`, `flyway-database-postgresql`, `ortools-java:9.15.6755` + OS native classifiers, `archunit-junit5:1.5.1`, `json-schema-validator:3.0.9`, `jspecify:1.0.1`), `<requiresUnpack>` in `service/pom.xml`, empty 5 module directories, real GitHub handles in `CODEOWNERS`. Push to `main`. |
| **M5** | Create `infra/local/docker-compose.yml` (`postgres:18` mounted at `/var/lib/postgresql` + `stoplight/prism:5` serving `contracts/api/openapi.yaml` on `:4010`). Draft `contracts/policy/policy.schema.json`. |
| **M1** | Design the single realistic 6-station electrified Indian Railways reference corridor (Up/Down main lines, 3 OHE Elementary Sections, 2 interlocking zones, ~30 TMS/SMMS/TDMS tasks, 20 COA trains, 3 BDMS blocks, 2 deliberately broken rows for quarantine). |
| **M2** | Run quick standalone Java 25 + OR-Tools `9.15.6755` JNI smoke test (`--enable-native-access=ALL-UNNAMED`) to confirm zero OS/DLL issues before Hour 5. |
| **M4** | Scaffold `frontend/` (React `19.3.1`, Vite `8.4.1`, TypeScript `7.0.2`, `openapi-typescript: 7.13.0`, `openapi-fetch: 0.17.0`), app shell, role-switcher header, and `NonProdReferenceBanner`. |

> **Gate 0 Check (Hour 2):** Every member pulls `main`, runs `docker compose up -d` (Postgres + Prism up), and sees empty `./mvnw test-compile` + `npm run dev` succeed.

---

### Block 2 — Hours 2 to 5: Contract Freeze (Gate 1 at Hour 5 — Strictly Sequenced!)

| Hour | Owner | Exact Action |
|---|---|---|
| **Hr 2–3** | **M5** | Merge `contracts/policy/policy.schema.json` and `backend/assurance/src/main/resources/policies/reference/reference-policy-v1.json` (`tier = REFERENCE_UNAPPROVED`, rule IDs for track overlap, spatial clearance, OHE power block + buffer, S&T disconnection + buffer, work compatibility matrix, crew/machine limits, objective order). |
| **Hr 3–4** | **M1** | Merge `backend/contracts/` (pure Java 25 records: `CorridorSection`, `OheElementarySection`, `ProtectionRequirement`, `WorkCompatibilityProfile`, `MaintenanceTask`, `TrainMovement`, `ExistingBlock`, `PlanningSnapshot`, `PlanCandidate`, `SolverOutcome`, `ValidationReport`, `PolicyCatalogue`, `CanonicalHash`, and ports `SourceAdapter`, `PlanningEngine`, `IndependentPlanValidator`) + `data/test-fixtures/weekly-corridor/` JSON bundle. |
| **Hr 4–5** | **M3** | Merge `contracts/api/openapi.yaml` (all 12 endpoints with realistic example JSON responses so Prism returns rich mock data!). Tag `main` as **`v0.1.0-contracts`**. |
| **Hr 4–5** | **M2 & M4** | **M2** reviews M1's Java records & writes fixture test loader. **M4** runs `npm run generate:api` at Hour 5 and verifies Prism mock serves all 12 endpoints on `http://localhost:4010`. |

> **Gate 1 Check (Hour 5):** `v0.1.0-contracts` is tagged on `main`. Every member rebases onto it. **Zero blocking from Hour 5 to Hour 16!**

---

### Block 3 — Hours 5 to 16 (Day 1 Main Sprint): Pure Parallel Core Build (Gate 2 at Hour 16)

Every member merges small PRs inside their own folder every 3–4 hours:

| Member | Hours 5–16 Isolated Build (Zero Dependency on Other Members' Code) |
|---|---|
| **M1** (`backend/ingestion/**`, `data/test-fixtures/**`) | Implement `SourceAdapter` implementations for TMS, SMMS, TDMS, COA, BDMS reading JSON/CSV bundles; crosswalk resolver; quarantine evaluator (catches missing OHE/location rows); idempotent replay; SHA-256 `CanonicalHash` verification; add `adversarial-conflicts/` and `infeasible-overload/` fixtures + unit tests. |
| **M2** (`backend/optimizer/**`) | Implement `CpSatPlanningEngine` (`PlanningEngine` port): `CandidateWindowBuilder`, `OptionalIntervalVar` scheduling, track `NoOverlap` + spatial clearance, linked OHE Elementary Section power-block + S&T Disconnection intervals & buffers, shadow-block compatibility bundling, `Cumulative` resource pools, COA train & BDMS clearance, lexicographic objective stages, and `CurrentProcessBaselineEvaluator` (siloed baseline). Test directly on M1's `weekly-corridor` fixture! |
| **M3** (`backend/service/**`) | Write `V001__initial_schema.sql` (Postgres 18), JPA/JDBC repositories, `ActorContext` role-switcher (`@Profile("!prod")`), `StartupSafetyGuard` (`prod` fail-fast), async `PlanJobService`, all 12 REST controllers (wired to tiny in-memory test stubs until Hour 16), `SeparationOfDutiesGuard`, `ReviewPacketExporter` (`json`/`csv`), and `503 HANDOFF_DISABLED`. |
| **M4** (`frontend/**`) | Build all core screens against live Prism mock (`http://localhost:4010`): (1) Role Switcher + `NON_PRODUCTION_REFERENCE` banner, (2) Source Health & Quarantine Steward table + mapping fix modal, (3) Snapshot Freeze + Weekly/Monthly Solve Runner + progress/cancel bar, (4) **Interactive Corridor Time-Space Timeline** (Engg/S&T/TRD color+pattern lanes, bundled/shadow block grouping, OHE/S&T badges, COA train paths, unassigned backlog), (5) Validation Report & Review panel. |
| **M5** (`backend/assurance/**`, `qa/contracts/**`) | Implement `SignedPolicyLoader` (verifies schema via NetworkNT `3.0.9`, checks expiry & `tier`), `DefaultIndependentPlanValidator` (completely independent interval/resource/OHE/S&T/compatibility sweep — zero imports from `optimizer`), **ArchUnit firewall test** (`qa/contracts/`), and adversarial unit tests proving every unsafe schedule is caught with exact rule IDs! |

> **Gate 2 Check (Hour 16):** `./mvnw verify` (all 5 backend modules + ArchUnit) and `cd frontend && npm run build` pass cleanly on `main`.

---

### Block 4 — Hours 16 to 20: Live Vertical Slice Wiring (Gate 3 at Hour 20 — End of Day 1 / Early Day 2!)

**Do NOT wait until Day 2 afternoon to connect everything!** Connect at Hour 16 while you still have 28 hours left:

1. **M3 (Lead):** Replace the temporary stubs in `backend/service` with the real Spring beans from **M1** (`SourceAdapter`s), **M2** (`CpSatPlanningEngine`), and **M5** (`DefaultIndependentPlanValidator`). Boot Spring Boot on `:8080` against local PostgreSQL 18.
2. **M4:** Switch `VITE_API_BASE_URL` from `http://localhost:4010` (Prism) to `http://localhost:8080` (live Spring Boot).
3. **All 5 Members Together (1-hour live integration check):** Click through the full loop in the browser:
   - Load `weekly-corridor` bundle -> see 5 sources green + 2 quarantined rows -> resolve mapping -> freeze snapshot -> click **Optimize Weekly Plan** -> real CP-SAT solves in seconds -> **Independent Validator** returns `PASSED` -> **Corridor Timeline** renders real bundled Engineering/S&T/TRD blocks + metrics!
4. Log any contract mismatches and fix via fast 5-minute CCR PRs right here.

> **Gate 3 Check (Hour 20):** Real end-to-end flow works live in the browser against real PostgreSQL + real CP-SAT + real Independent Validator!

---

### Block 5 — Hours 20 to 34 (Day 2 Main Sprint): High-Impact Polish & Judge-Winning Features (Gate 4 at Hour 34)

Now that the core system works end-to-end, all 5 members sprint in parallel to add the standout SIH26027 features:

| Member | Hours 20–34 Parallel Polish Tasks |
|---|---|
| **M1** | Add `monthly-corridor/` fixture (4 weeks, ~120 tasks) and a pre-built **What-If Emergency Scenario** (urgent rail defect + freight train surge) + verify mapping resolution updates snapshot eligibility live. |
| **M2** | Add external-thread `CpSolver.stopSearch()` cancellation, single-worker (`num_search_workers = 1`) `solveWithAssumptions()` verified infeasible-core reasons, tune monthly solve time (<15s feasible incumbent), and verify matched baseline metrics (siloed vs. integrated availability % and closure hours saved). |
| **M3** | Polish `POST /plans/{id}/revisions` (manual task move -> creates Revision 2 + triggers instant `IndependentPlanValidator`), `GET /plans/compare` (side-by-side metric delta), Separation of Duties enforcement (`403` when creator tries to approve own revision), audit trail endpoint, and verified `prod` fail-fast test. |
| **M4** | Wire **What-If Scenario + Side-by-Side Plan Comparison** UI, **Manual Revision Editor** (letting a planner move a task to trigger a live Validator `FAILED` block vs `PASSED`), **Explainability & Unassigned Reasons** drawer, KPI comparison cards (Critical Asset Availability %, Closure Minutes Saved, Bundled Blocks), and **Download Audit Packet (`JSON`/`CSV`)** button. |
| **M5** | Write end-to-end integration test (`qa/integration/`) covering: unsafe manual edit blocked, self-approval blocked (`403`), `prod` startup fails closed on reference policy, and valid revision approves + exports cleanly. Prepare the **5-Minute Live Demo Script** and architecture evidence checklist. |

> **Gate 4 Check (Hour 34 — STRICT FEATURE FREEZE!):** Zero new features or contract edits after Hour 34.

---

### Block 6 — Hours 34 to 42: Bug Bash & Clean-Start Verification (Gate 5 at Hour 42)

- Run a full clean-slate reset (`docker compose down -v`, `docker compose up -d`, `./mvnw verify`, boot backend, boot frontend).
- Walk through all **5 judge scenarios** without touching code:
  1. **Data Quality & Quarantine:** Load bundle -> show quarantined missing-OHE row -> fix mapping as `Data Steward`.
  2. **Weekly Integrated Optimization:** Freeze snapshot -> solve -> show real CP-SAT bundling Engineering + S&T + TRD under one OHE Power Block + S&T Disconnection -> show real Availability % & Closure Minutes Saved vs. Siloed Baseline.
  3. **What-If & Monthly Horizon:** Inject urgent defect / freight surge -> compare Plan A vs Plan B side-by-side.
  4. **Independent Safety Firewall (Big Judge Moment!):** Manually shift a heavy track machine into conflict with an OHE tower wagon / live train -> **Independent Validator** immediately blocks with exact Policy Rule ID & disables Approve! Shift to a safe slot -> Validator passes!
  5. **Human Authority & Governance:** Try approving as the same user who created the revision -> server returns `403 SEPARATION_OF_DUTIES_VIOLATION` -> switch role to `Approver` -> approve -> download auditable JSON/CSV packet showing snapshot hash, policy version, solver status, validator pass, and `NON_PRODUCTION_REFERENCE` watermark (and show handoff safely disabled `503 HANDOFF_DISABLED`).

---

### Block 7 — Hours 42 to 48: Rehearsal & Backup Protection

- Record a crisp **3-minute screen recording** of the 5 scenarios above as an emergency backup if demo venue network/display glitches.
- Rehearse the **5-minute pitch** where each member explains their owned vertical (45–60 seconds each):
  - **M1:** 5-source integration (TMS/SMMS/TDMS/COA/BDMS), dual railway topology, quarantine & lineage.
  - **M2:** Real CP-SAT formulation, OHE/S&T coupling, shadow-block bundling, infeasible core & baseline gains.
  - **M3:** Production-ready Spring Boot 4.2 + PostgreSQL 18 architecture, immutable snapshots/revisions, SoD & Two-Mode fail-fast guard.
  - **M4:** Live walkthrough of Corridor Timeline, What-If comparison, Explainability, and Approval/Export flow.
  - **M5:** Independent Validator firewall (ArchUnit proof), versioned policy governance, and production onboarding path.

---

## 5. Strict 48-Hour Rules to Prevent Last-Minute Disasters

1. **Merge to `main` every 3–4 hours** — never sit on an unmerged branch for 12 hours!
2. **Every 2 hours, 3-minute standing check-in** — "What did you merge? What's next? Need a 5-minute CCR?"
3. **Never let AI touch outside your owned folder** — run `git diff --name-only origin/main` before EVERY commit.
4. **No new features after Hour 34** — a rock-solid 90% feature set beats a broken 110% feature set every time.
5. **Never fake results** — run real CP-SAT on real sanitized fixtures, show honest `OPTIMAL`/`FEASIBLE`/`INFEASIBLE` statuses, and keep the `NON_PRODUCTION_REFERENCE` banner visible (judges heavily reward engineering honesty and safety discipline on Indian Railways problems!).
