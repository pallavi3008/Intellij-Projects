# SIH26027 System & Codebase Architecture

**Version:** 2.0  
**Date:** 8 December 2026  
**Status:** Production target architecture & engineering contract for the five-member team  
**Companion Documents:**
- [01_SIH26027_Production_PRD.md](./01_SIH26027_Production_PRD.md)
- [03_SIH26027_Parallel_Implementation_and_AI_Execution_Plan.md](./03_SIH26027_Parallel_Implementation_and_AI_Execution_Plan.md)
- [../AGENTS.md](../AGENTS.md)

---

## 1. Architectural Style & Core Decisions

The system is a **Modular Monolith with Role-Separated Runtime Profiles**. The backend is one Maven multi-module reactor (`backend/pom.xml`) compiled into one immutable versioned container image. At runtime, the same image boots in a strict role via `BLOCKPLANNER_RUNTIME_ROLE` (`api`, `ingest-worker`, `solve-worker`, or disabled `handoff-worker`).

This gives a five-person team **clean compile-time boundaries, single-artifact release integrity, and independent horizontal scaling of CPU-heavy CP-SAT workers**, without the operational tax of distributed microservices.

### 1.1 Locked Technical Baseline (Verified Latest Stable Versions — Dec 2026)

| Layer | Locked Choice & Exact Stable Pin | Mandatory Implementation Guardrails |
|---|---|---|
| **JVM** | **Java 25 LTS** (pinned Eclipse Temurin 25 in CI & containers, `--release 25`) | Use Java `record`s, sealed interfaces, `java.time.Instant`/`ZoneId`, and `org.jspecify:jspecify:1.0.1` `@NullMarked` across domain models. |
| **Backend Framework** | **Spring Boot `4.2.0`** (Spring Framework 7.1.x, Jakarta EE 11) | **Critical Boot 4 Rules:** (1) JSON databind uses **Jackson 3** (`tools.jackson.core:jackson-databind`, Boot-managed BOM `3.1.8`, `JsonMapper`; only `com.fasterxml.jackson.annotation.*` stays on legacy package). (2) Starters are modularized — explicitly declare `spring-boot-starter-flyway` + `flyway-database-postgresql` (Boot-managed Flyway `12.11.0`). (3) Use `RestClient` / `RestTestClient` (not deprecated `RestTemplate`) and `@MockitoBean` / `@MockitoSpyBean` (not removed `@MockBean`). |
| **Build System & Guardrails** | **Maven `3.9.x` / `3.10.x`** multi-module reactor (`./mvnw`) | Curated `<dependencyManagement>` BOM in `backend/pom.xml` (owned by M3). Pin `maven-enforcer-plugin:3.7.0` (`bannedDependencies`), `archunit-junit5:1.5.1`, `spotless-maven-plugin:3.12.0`, and `com.networknt:json-schema-validator:3.0.9` (Jackson 3 native). |
| **Optimization** | **Google OR-Tools CP-SAT Java (`9.15.6755`)** | Include `ortools-java` + platform native runtimes (`ortools-linux-x86-64`, `ortools-linux-aarch64`, `ortools-win32-x86-64`). Configure `<requiresUnpack>` in `spring-boot-maven-plugin`. Load `Loader.loadNativeLibraries()` **only** in `solve-worker` (and optimizer tests) and pass JVM flag `--enable-native-access=ALL-UNNAMED` (Java 25 JNI restriction) to `solve-worker` and optimizer Surefire config only. |
| **Database** | **PostgreSQL 18** (`postgres:18`) + **Flyway `12.11.0`** (`V001`–`V007`) | Forward-only migrations. Durable job queues use `SELECT ... FOR UPDATE SKIP LOCKED` + lease fencing (`lease_version`). Append-only tables protected by DB triggers. **Docker note:** PostgreSQL 18 mounts its volume at `/var/lib/postgresql` (internal `PGDATA=/var/lib/postgresql/18/docker`), NOT `/var/lib/postgresql/data`. Add PostGIS only if approved geometry requires spatial queries. |
| **API Contract** | **OpenAPI 3.1** (`contracts/api/openapi.yaml`) | Contract-first source of truth. Linted in CI (Redocly/Spectral). Local **Prism** mock server unblocks frontend development from Day 3. |
| **Frontend** | **Node.js 26 LTS** (min `22.19+`), **React `19.3.1`**, **Vite `8.4.1`** (`@vitejs/plugin-react: 6.3.1`), **TypeScript `7.0.2`** | Strict typed client generated via `openapi-typescript: 7.13.0` + `openapi-fetch: 0.17.0`. Zero hand-edits in `frontend/src/api/generated/`. CI fails on OpenAPI client drift. Linted with `eslint: 10.15.0`. |
| **Identity** | **OIDC / OAuth2** via Spring Security adapter | `prod` requires railway-approved OIDC provider. `dev`/`sit-sandbox` uses local Keycloak/dev OIDC container; local auth beans are hard-excluded in `prod`. |
| **Testing** | JUnit 5, **Testcontainers `2.0.5`** (Boot-managed), **ArchUnit `1.5.1`**, **Vitest `5.1.2`**, **Playwright `1.65.2`** | Zero live credentials or production railway data in CI. All tests run on sanitized fixtures in `data/test-fixtures/`. |

> **Why single-pattern ingestion (no Spring Batch)?** All background work (`ingest-worker`, `solve-worker`, `handoff-worker`) uses one unified, inspectable PostgreSQL leasing pattern (`FOR UPDATE SKIP LOCKED` + chunked streaming + cursor watermarks). Avoiding Spring Batch eliminates 9 extra metadata tables and dual job-state engines while staying easy to monitor and recover.

---

## 2. Two-Mode Operational Safety Guard

To prevent development paralysis while maintaining strict production safety, the backend enforces a mandatory runtime mode check on startup (`StartupSafetyGuard` in `backend/service/configuration/`):

| Profile | Policy Tier Allowed | Source Adapters Allowed | Identity Provider | Watermark / Guard Behavior |
|---|---|---|---|---|
| `dev` / `sit-sandbox` | `REFERENCE_UNAPPROVED` or `APPROVED` | Reference File/CSV/JSON & Mock-REST adapters + live staging adapters | Local dev OIDC (Keycloak/mock issuer) | Every API response header (`X-BlockPlanner-Mode: NON_PRODUCTION_REFERENCE`), UI banner, and export packet is visibly stamped non-production. |
| `prod` | **Strictly `APPROVED`** (valid effective window + verified SHA-256 digest & approver metadata) | **Strictly owner-approved live adapters** | **Strictly railway OIDC IdP** | **Fail-Fast Startup Abort:** Application refuses to boot if any `test-fixtures` path, reference adapter bean, dev auth profile, or unapproved/expired policy is active. Handoff remains disabled unless explicitly enabled by signed deployment flag. |

---

## 3. System Context & Runtime Topology

```text
                      Planner / Steward / Approver Browser
                                       │
                      HTTPS (Railway-approved TLS Ingress)
                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                 Spring Boot Image — Role: api (Stateless)                    │
│  • OIDC AuthN + RBAC / Corridor Scope / Separation-of-Duties                 │
│  • REST Controllers (/api/v1) + Input Validation + Idempotency               │
│  • Snapshot Freeze, Job Submission, Review/Approval, What-If, Export         │
│  • NO OR-Tools JNI loaded; NO direct source polling in HTTP threads          │
└───────┬──────────────────────────────┬───────────────────────────────────────┘
        │ OIDC Introspection / JWKS    │ Short ACID Transactions
        ▼                              ▼
┌───────────────────┐    ┌─────────────────────────────────────────────────────┐
│ Railway Identity  │    │                PostgreSQL 18                        │
│ Provider (OIDC)   │    │  • Source revisions, crosswalks & quarantine        │
└───────────────────┘    │  • Immutable planning_snapshots & plan_revisions    │
                         │  • Durable job queues (SKIP LOCKED + lease fence)   │
                         │  • Validation runs, review_events, audit_events     │
                         │  • Transactional outbox_events                      │
                         └───────┬────────────────────────┬────────────────────┘
                                 │                        │
            ┌────────────────────┘                        └────────────────────┐
            ▼                                                                  ▼
┌─────────────────────────────────────────┐   ┌──────────────────────────────────────────┐
│  Same Image — Role: ingest-worker       │   │  Same Image — Role: solve-worker         │
│  • Claims source_import_jobs            │   │  • Claims plan_jobs (SKIP LOCKED)        │
│  • Calls isolated SourceAdapters:       │   │  • Loads frozen snapshot + policy bundle │
│    TMS / SMMS / TDMS / COA / BDMS       │   │  • Initializes OR-Tools CP-SAT JNI       │
│  • Normalizes, maps IDs, quarantines    │   │  • Solves w/ external cancel heartbeat   │
│  • Writes canonical_record_revisions    │   │  • Runs IndependentPlanValidator         │
└─────────────────────────────────────────┘   │  • Persists candidate + validation run   │
                                              └──────────────────────────────────────────┘

[Optional — Disabled by Default]
Same Image — Role: handoff-worker
  • Polls outbox_events ONLY for approved revisions after signed release gate
  • Delivers to authorized BDMS/COA endpoint and stores acknowledgement/retry state
```

### Trust Boundaries

1. **Ingress & Identity Boundary:** Every `/api/v1` request passes server-side JWT/OIDC verification, corridor/department scope check, and role check before invoking any use case. UI visibility is never a security control.
2. **Source Ingestion Boundary:** Raw external data enters exclusively through `SourceAdapter` implementations in `backend/ingestion`, is schema-validated, mapped via effective-dated crosswalks, and hashed before entering canonical tables. Missing required safety/location attributes quarantine the row rather than silently defaulting.
3. **Immutable Snapshot Boundary:** A `PlanningSnapshot` freezes exact source revisions, corridor topology version, policy catalogue version, and data-quality status with a canonical SHA-256 digest. Subsequent source updates create a new snapshot; reviewed plans are never rewritten.
4. **Optimizer / Assurance Firewall:** `backend/optimizer` proposes a schedule; `backend/assurance` independently recomputes every applicable hard rule from the identical frozen snapshot and policy bundle. `assurance` has zero compile-time or runtime dependency on `optimizer` and never trusts `SolverStatus`.
5. **Approval & Handoff Boundary:** Only a revision with `ValidationStatus.PASSED`, current policy/source validity, and a separation-of-duties-compliant approver can transition to `APPROVED`. Export packets carry full cryptographic lineage; external handoff stays disabled until separately signed off.

---

## 4. Frozen Repository Layout & Path Ownership

Ownership is **strictly exclusive at the path level** and enforced via GitHub `CODEOWNERS` + branch protection.

```text
sih26027-block-planner/
├── AGENTS.md                               # Shared AI coding rules & Boot 4/Jackson 3 guardrails (M3)
├── CODEOWNERS                              # Automated PR review routing by path (M3)
├── README.md                               # Quickstart & single build/test commands (M3)
├── .editorconfig / .gitignore / .gitattributes                                        (M3)
├── .github/workflows/                      # CI: backend, frontend, drift, ArchUnit, security, release (M5)
├── backend/
│   ├── pom.xml                             # Parent Maven reactor + pre-populated BOM + Enforcer + Spotless (M3)
│   ├── contracts/                          # Pure Java 25 domain records, ports, CanonicalHash, policy DTOs (M1)
│   │   ├── pom.xml
│   │   └── src/main/java/in/railways/blockplanner/contracts/
│   │       ├── domain/                     # MaintenanceTask, CorridorSection, OheElementarySection, Snapshot...
│   │       ├── hashing/                    # CanonicalHash (deterministic SHA-256 over Jackson 3 canonical JSON)
│   │       ├── policy/                     # PolicyCatalogue DTOs mirroring M5's policy.schema.json
│   │       ├── ports/inbound/              # PlanningEngine, IndependentPlanValidator, PlanUseCases
│   │       ├── ports/outbound/             # SourceAdapter, HandoffAdapter, PolicyCatalogueProvider
│   │       └── validation/                 # ValidationReport, RuleFinding, ValidationStatus
│   ├── ingestion/                          # 5 source adapters + reference test adapters + reconciliation (M1)
│   │   ├── pom.xml
│   │   └── src/main/java/in/railways/blockplanner/ingestion/
│   │       ├── application/                # ImportOrchestrator, QuarantineEvaluator
│   │       ├── mapping/                    # Effective-dated CrosswalkResolver, DualTopologyMapper
│   │       ├── reconciliation/             # RevisionReconciler, FreshnessEvaluator
│   │       ├── source/tms/
│   │       ├── source/smms/
│   │       ├── source/tdms/
│   │       ├── source/coa/
│   │       ├── source/bdms/
│   │       └── reference/                  # Strictly non-prod file/JSON fixture adapters (@Profile("!prod"))
│   ├── optimizer/                          # Google OR-Tools CP-SAT Java scheduling engine (M2)
│   │   ├── pom.xml
│   │   └── src/main/java/in/railways/blockplanner/optimizer/
│   │       ├── application/                # CpSatPlanningEngine (implements PlanningEngine)
│   │       ├── candidates/                 # CandidateWindowBuilder, WorkCompatibilityResolver
│   │       ├── model/                      # IntervalModelBuilder, DualTopologyConstraintBuilder, CouplingBuilder
│   │       ├── objective/                  # LexicographicObjectiveRunner, PriorityScorer
│   │       ├── solver/                     # NativeLoader, CancellationBridge, InfeasibleCoreAnalyzer
│   │       ├── baseline/                   # CurrentProcessBaselineEvaluator
│   │       └── explanation/                # AssignmentEvidenceBuilder
│   ├── assurance/                          # Independent policy loader & hard-rule validator (M5)
│   │   ├── pom.xml
│   │   └── src/main/java/in/railways/blockplanner/assurance/
│   │       ├── application/                # DefaultIndependentPlanValidator
│   │       ├── policy/                     # SignedPolicyLoader, PolicyIntegrityVerifier
│   │       ├── rules/                      # Independent rule evaluators (zero optimizer imports)
│   │       ├── evidence/                   # ValidationReportAssembler
│   │       └── src/main/resources/policies/
│   │           ├── reference/              # Watermarked non-prod reference policy pack
│   │           └── approved/               # Production signed policy bundles (owner-supplied)
│   └── service/                            # Spring Boot 4.2.0 composition, REST, DB, jobs, security (M3)
│       ├── pom.xml
│       └── src/main/java/in/railways/blockplanner/service/
│           ├── BlockPlannerApplication.java
│           ├── api/rest/                   # Controllers + GlobalExceptionHandler (ProblemDetail + error codes)
│           ├── application/usecase/        # Import, Snapshot, Plan, WhatIf, Compare, Export use cases
│           ├── application/job/            # SkipLockedJobClaimer, SolveWorkerRunner, IngestWorkerRunner
│           ├── application/review/         # ReviewPlanUseCase + SeparationOfDutiesGuard
│           ├── configuration/              # StartupSafetyGuard, Role wiring, Jackson 3 JsonMapper config
│           ├── security/                   # OIDC adapter, ScopeAuthorizer, DevAuthConfig (@Profile("!prod"))
│           ├── persistence/entity/         # JPA/JDBC entities
│           ├── persistence/repository/     # Repositories + SKIP LOCKED native queries
│           ├── persistence/mapper/         # Explicit contract <-> entity mappers
│           ├── outbox/                     # TransactionalOutboxWriter + disabled HandoffDispatcher
│           ├── export/                     # Auditable CSV/JSON review packet exporter
│           └── observability/              # CorrelationIdFilter, Micrometer metrics, granular HealthIndicators
│       └── src/main/resources/
│           ├── application.yml
│           ├── application-api.yml
│           ├── application-ingest-worker.yml
│           ├── application-solve-worker.yml
│           ├── application-prod.yml
│           └── db/migration/               # Flyway V001..V007
├── contracts/
│   ├── api/
│   │   ├── openapi.yaml                    # Public /api/v1 OpenAPI 3.1 contract (M3)
│   │   └── errors.yaml                     # Stable machine-readable error catalogue (M3)
│   ├── domain/                             # Canonical JSON Schemas v1 (M1)
│   │   ├── maintenance_task.v1.schema.json
│   │   ├── asset.v1.schema.json
│   │   ├── corridor_section.v1.schema.json
│   │   ├── ohe_elementary_section.v1.schema.json
│   │   ├── train_movement.v1.schema.json
│   │   ├── freight_forecast.v1.schema.json
│   │   ├── existing_block.v1.schema.json
│   │   ├── planning_snapshot.v1.schema.json
│   │   ├── plan_candidate.v1.schema.json
│   │   └── validation_report.v1.schema.json
│   └── policy/
│       └── policy.schema.json              # Policy document schema (M5 — single owner of policy schema & values)
├── data/
│   └── test-fixtures/                      # Sanitized fictional fixtures, CI/dev-only (M1)
│       ├── baseline-corridor-weekly/
│       ├── baseline-corridor-monthly/
│       ├── adversarial-conflicts/
│       ├── infeasible-overload/
│       └── data-quality-edge-cases/
├── frontend/                               # React 19.3 + TypeScript 7 + Vite 8 planner app (M4)
│   ├── package.json
│   ├── package-lock.json
│   └── src/
│       ├── app/
│       ├── api/generated/                  # Generated via openapi-typescript; NEVER hand-edited
│       ├── api/client.ts                   # openapi-fetch typed wrapper + auth/error handling
│       ├── components/                     # Shared accessible UI primitives + NonProdBanner
│       ├── features/imports/               # Source health, freshness & quarantine resolution
│       ├── features/planning/              # Snapshot creation, weekly/monthly & what-if job form
│       ├── features/plans/                 # Corridor timeline, OHE/S&T overlay, backlog, diff comparison
│       ├── features/reviews/               # Validation report, revisions, approval & export
│       └── test/                           # Vitest + Playwright tests
├── qa/
│   ├── contracts/                          # ArchUnit boundary tests + JSON Schema/OpenAPI checks (M5)
│   ├── integration/                        # End-to-end Testcontainers vertical slice tests (M5)
│   ├── security/                           # RBAC, corridor scope, separation-of-duties & prod guard tests (M5)
│   ├── performance/                        # Target-scale API, queue & crash-recovery tests (M5)
│   └── optimizer-benchmarks/               # CP-SAT weekly/monthly solver benchmarks (M2 ONLY)
├── infra/
│   ├── local/docker-compose.yml            # Local Postgres 18 + Mock OIDC + Prism OpenAPI Mock (M5)
│   ├── container/Dockerfile                # Multi-stage Java 25 LTS + OR-Tools native unpack image (M5)
│   ├── observability/                      # Prometheus/Grafana/alert templates (M5)
│   └── environments/                       # Railway-approved environment manifests (M5)
└── docs/                                   # Architecture, PRD, Implementation Plan, Runbooks
```

---

## 5. Module Dependency Graph & Automated Boundary Enforcement

### 5.1 Compile-Time Dependency Matrix

| Module | Allowed Compile Dependencies | Explicitly Banned (Enforced by Maven Enforcer + ArchUnit) |
|---|---|---|
| `contracts` | JDK 25, `jackson-annotations`, `tools.jackson.core:jackson-databind` (canonical hashing only), JSpecify `1.0.1` `@NullMarked` | Spring, JPA/JDBC, OR-Tools, HTTP clients, `ingestion`, `optimizer`, `assurance`, `service` |
| `ingestion` | `contracts`, approved HTTP/CSV/JSON parser libraries | `service`, `optimizer`, `assurance`, Spring Web, JPA entities |
| `optimizer` | `contracts`, `com.google.ortools:ortools-java` (+ native runtime classifiers) | Spring (`org.springframework.*`), JPA, `service`, `ingestion`, `assurance` |
| `assurance` | `contracts`, JSON Schema / signature verifier library | **`optimizer` (strict firewall)**, Spring Web, JPA, `service`, OR-Tools |
| `service` | `contracts`, `ingestion`, `optimizer`, `assurance`, Spring Boot 4.2 starters, PostgreSQL, Flyway | Controllers importing `persistence.*`, `optimizer.*`, or `assurance.rules.*` directly |
| `frontend` | `openapi-typescript` generated types + `openapi-fetch` + React/UI libraries | Duplicated scheduling rules, policy calculations, or client-only auth enforcement |

### 5.2 Automated CI Guardrails (Owned by M5)

1. **Maven Enforcer (`bannedDependencies`):** Fails `mvn compile` immediately if any module pulls in a forbidden artifact (e.g., `spring-boot-starter` in `contracts` or `ortools-java` in `assurance`).
2. **ArchUnit Suite (`qa/contracts/`):** Runs on every PR to verify:
   - `noClasses().that().resideInAPackage("..assurance..").should().dependOnClassesThat().resideInAPackage("..optimizer..")`
   - `noClasses().that().resideInAPackage("..contracts..").should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..", "com.google.ortools..")`
   - `noClasses().that().resideInAPackage("..service.api.rest..").should().dependOnClassesThat().resideInAnyPackage("..service.persistence..", "..optimizer..", "..assurance.rules..")`
3. **OpenAPI Drift Check:** CI regenerates `frontend/src/api/generated/` from `contracts/api/openapi.yaml` and fails if uncommitted diff exists.
4. **Spotless Code Formatting:** Consistent Java & TypeScript formatting prevents noisy AI formatting diffs during merges.

---

## 6. Upgraded Railway Canonical Domain Model (`backend/contracts`)

Every domain type is an immutable Java 25 `record` with explicit units, timezone semantics, and JSpecify nullability.

### 6.1 Railway Dual Topology & Protection Coupling (Critical Upgrade)

To accurately schedule Engineering, S&T, and TRD together without safety errors, `contracts` explicitly models:

1. **`CorridorSection` (Traffic / Signaling Topology):**
   - `sectionId`, `divisionCode`, `corridorCode`, `fromStationCode`, `toStationCode`, `lineId` (e.g., `UP_MAIN`, `DN_MAIN`, `MID_LINE`), `startKm`, `endKm` (integer meters for exact math), `electrified`, `effectiveFrom`, `effectiveTo`.
2. **`OheElementarySection` (Traction Electrical Topology):**
   - `elementarySectionId`, `substationCode`, `coveredTrackSpans` (list of `(sectionId, lineId, fromMeter, toMeter)`), `adjacentNeutralSectionIds`, `deEnergizeBufferMinutes`, `reEnergizeBufferMinutes`.
3. **`ProtectionRequirement` (Task-Level Safety Coupling):**
   - `requiresTrafficBlock` (boolean), `requiresPowerBlockOhe` (boolean), `affectedElementarySectionIds` (set), `requiresStDisconnection` (boolean), `affectedInterlockingZoneIds` (set), `requiresAdjacentLineCaution` (boolean), `setupMinutes`, `clearanceMinutes`.
4. **`WorkCompatibilityProfile` (Integrated & Shadow Block Rules):**
   - `workCategory` (e.g., `HEAVY_TRACK_MACHINE`, `MANUAL_PWAY`, `OHE_TOWER_WAGON`, `ST_POINT_GEAR`, `ST_CABLE_INSPECTION`), `occupiesRailHead` (boolean), `allowsShadowCoWork` (boolean), `minSpatialSeparationMeters` (int), `incompatibleWorkCategories` (set — loaded from policy catalogue).
5. **`MaintenanceTask`:**
   - `canonicalTaskId`, `sourceSystem` (`TMS|SMMS|TDMS`), `sourceRecordId`, `sourceRevision`, `department` (`ENGINEERING|ST|TRD`), `assetId`, `sectionId`, `lineId`, `fromMeter`, `toMeter`, `workCategory`, `durationMinutes`, `earliestStartUtc`, `dueAtUtc`, `criticalityTier`, `mandatoryFlag`, `priorityFactors` (structured map for explainability), `protectionRequirement`, `resourceNeeds`, `predecessorTaskIds`, `sourceExtractedAtUtc`.

### 6.2 Time, Precision & Canonical Hashing

- All persisted timestamps use UTC `Instant` alongside `sourceTimezone` (e.g., `Asia/Kolkata`).
- Optimizer integer time unit is **integer epoch minutes** (`long`, interval convention `[startMinute, endMinute)`). All durations/buffers convert through one tested `TimeUnitConverter` in `contracts`; values outside safe `long`/CP-SAT domain bounds fail explicitly rather than overflowing or silently rounding.
- **`CanonicalHash`** (`contracts/hashing/`): Uses Jackson 3 `JsonMapper` configured with `SORT_PROPERTIES_ALPHABETICALLY=true`, UTC ISO-8601 dates, and deterministic UTF-8 SHA-256 so M1, M3, and M5 always produce bit-identical digests for `PlanningSnapshot` and `PlanRevision`.

---

## 7. Complete REST API Contract (`/api/v1`)

`contracts/api/openapi.yaml` (owned by M3) is the single source of truth. All external JSON uses `snake_case`.

| Method & Path | Use Case | Required Controls & Response Semantics |
|---|---|---|
| `GET /api/v1/corridors` | List authorized corridors, sections, and OHE topology versions. | Scoped to user's division/corridor claims. |
| `GET /api/v1/policies` | List available policy catalogue versions, tiers (`APPROVED` vs `REFERENCE_UNAPPROVED`), effective dates. | Server filters out unapproved policies in `prod`. |
| `POST /api/v1/import-jobs` | Trigger authorized source import/reconciliation. | `Idempotency-Key` header required; returns `202 Accepted` + `job_id`. |
| `GET /api/v1/import-jobs/{jobId}` | Poll import status, counts, source revision, freshness lag. | Scope-checked; never leaks credentials or unrestricted raw payloads. |
| `GET /api/v1/import-jobs/{jobId}/quarantine` | List quarantined rows with actionable error codes and field paths. | Data Steward / Planner role. |
| `POST /api/v1/mappings/resolve` | Submit effective-dated external-to-canonical ID crosswalk resolution. | Data Steward role; audited; enables clean re-import/reconciliation. |
| `POST /api/v1/planning-snapshots` | Freeze an immutable planning snapshot for corridor, horizon (`WEEKLY|MONTHLY`), and policy version. | `Idempotency-Key`; persists exact source revisions + SHA-256 hash + quality warnings. |
| `GET /api/v1/planning-snapshots` | List snapshots by corridor, horizon, and freshness state. | Paginated; scope-filtered. |
| `GET /api/v1/planning-snapshots/{snapshotId}` | Inspect full snapshot lineage, source freshness, included/excluded task counts. | Immutable response. |
| `POST /api/v1/plan-jobs` | Queue a weekly/monthly solve (or **What-If scenario** via optional `what_if_overrides` creating a derived snapshot). | `Idempotency-Key`; returns `202 Accepted` + `job_id` + `Retry-After`. |
| `GET /api/v1/plan-jobs/{jobId}` | Poll job progress, solver status, incumbent metrics, and resulting `plan_id`/`revision_id`. | Explicit states: `QUEUED`, `RUNNING`, `OPTIMAL`, `FEASIBLE`, `INFEASIBLE`, `MODEL_INVALID`, `UNKNOWN`, `CANCELLED`, `FAILED`. |
| `POST /api/v1/plan-jobs/{jobId}/cancel` | Request cooperative cancellation of a queued or running solve job. | Signals DB cancellation flag -> `solve-worker` calls `CpSolver.stopSearch()`; audited. |
| `GET /api/v1/plans` | List plans by corridor, horizon, approval state. | Paginated; scope-filtered. |
| `GET /api/v1/plans/{planId}` | Read plan metadata + specified/latest immutable revision summary. | Always includes explicit `revision_number` & `revision_id` (no silent drift). |
| `GET /api/v1/plans/{planId}/revisions` | List revision lineage (solver origin, parent revision, validation status, review state). | Append-only history. |
| `GET /api/v1/plans/{planId}/revisions/{revisionNumber}` | Full revision payload: assignments, bundled/shadow blocks, OHE/S&T impacts, unassigned evidence, validation report, baseline metrics. | Immutable; cacheable by ETag (`content_hash`). |
| `POST /api/v1/plans/{planId}/revisions` | Propose a manual schedule adjustment against a parent revision. | Creates new immutable revision + runs `IndependentPlanValidator` synchronously or via bounded job; never mutates parent. |
| `GET /api/v1/plans/compare?leftRevisionId={a}&rightRevisionId={b}` | Side-by-side comparison of two revisions or what-if scenarios. | Reports delta in availability, scheduled tasks, occupation minutes, train impact, and explicitly flags if snapshots differ. |
| `POST /api/v1/plans/{planId}/reviews` | Submit `APPROVE`, `REJECT`, or `REQUEST_REVISION` on a specific `revision_id`. | Enforces role, corridor scope, **separation of duties**, `ValidationStatus.PASSED`, and policy/source non-expiry. |
| `GET /api/v1/plans/{planId}/exports/{format}` | Download auditable review packet (`json` or `csv`). | Embeds snapshot/policy/solver/validator/approval lineage + non-prod watermark if outside `prod`. |
| `POST /api/v1/plans/{planId}/handoffs` | Request downstream delivery of an `APPROVED` revision. | Returns `503 HANDOFF_DISABLED` until external owner signoff flag is enabled; uses transactional outbox. |

**Stable Error Codes (`contracts/api/errors.yaml` — RFC 9457 `ProblemDetail`):**  
`INVALID_INPUT`, `STALE_SOURCE`, `MAPPING_REQUIRED`, `POLICY_UNAPPROVED`, `POLICY_EXPIRED`, `MODEL_INVALID`, `INFEASIBLE`, `SOLVER_LIMIT`, `VALIDATION_FAILED`, `ROLE_NOT_ALLOWED`, `SEPARATION_OF_DUTIES_VIOLATION`, `STALE_REVISION`, `APPROVAL_REQUIRED`, `HANDOFF_DISABLED`, `HANDOFF_REJECTED`, `SOURCE_UNAVAILABLE`, `IDEMPOTENCY_CONFLICT`.

---

## 8. Persistence, Concurrency & Flyway Migrations (`backend/service`)

### 8.1 Unified Forward-Only Flyway Migration Plan

| Migration | Tables & Purpose |
|---|---|
| `V001__create_source_and_mapping_tables.sql` | `source_registry`, `source_import_jobs`, `source_revisions`, `external_id_mappings`, `quarantined_records`, `canonical_record_revisions` |
| `V002__create_snapshot_tables.sql` | `planning_snapshots`, `planning_snapshot_inputs` |
| `V003__create_job_and_plan_tables.sql` | `plan_jobs`, `plans`, `plan_revisions`, `plan_assignments`, `plan_unassigned_tasks` |
| `V004__create_validation_and_review_tables.sql` | `validation_runs`, `validation_findings`, `review_events` |
| `V005__create_audit_idempotency_outbox_tables.sql` | `audit_events`, `idempotency_keys`, `outbox_events` |
| `V006__add_job_leasing_and_fencing_indexes.sql` | Partial indexes on `(status, lease_expires_at)` for `plan_jobs`, `source_import_jobs`, `outbox_events` to keep `SKIP LOCKED` claims sub-millisecond |
| `V007__enforce_append_only_triggers.sql` | PostgreSQL `BEFORE UPDATE OR DELETE` trigger raising exception on `planning_snapshots`, `plan_revisions`, `review_events`, and `audit_events` |

### 8.2 Race-Free Worker Leasing (`FOR UPDATE SKIP LOCKED` + Fencing)

Both `ingest-worker` and `solve-worker` claim jobs in a short transaction:

```sql
WITH next_job AS (
    SELECT id
    FROM plan_jobs
    WHERE (status = 'QUEUED')
       OR (status = 'RUNNING' AND lease_expires_at < NOW() AND attempt_count < max_attempts)
    ORDER BY created_at ASC
    FOR UPDATE SKIP LOCKED
    LIMIT 1
)
UPDATE plan_jobs j
SET status = 'RUNNING',
    lease_owner = :workerId,
    lease_version = j.lease_version + 1,
    lease_expires_at = NOW() + (:leaseSeconds || ' seconds')::interval,
    attempt_count = j.attempt_count + 1,
    started_at = COALESCE(j.started_at, NOW())
FROM next_job
WHERE j.id = next_job.id
RETURNING j.*;
```

- **Heartbeat & Cancellation Loop:** While CP-SAT runs on a worker thread (with NO open DB transaction), a lightweight scheduler extends `lease_expires_at` every `leaseSeconds / 3` using `WHERE id = :id AND lease_version = :leaseVersion` and checks `cancel_requested = true`. If `cancel_requested` is true (or lease renewal returns 0 rows because another worker fenced it), the monitor thread calls `CpSolver.stopSearch()` immediately.
- **Fenced Terminal Write:** Persisting the final `plan_revision` + `validation_run` + `plan_jobs` terminal status executes in one short ACID transaction guarded by `WHERE id = :id AND lease_version = :leaseVersion`. A crashed/zombie worker can never overwrite a recovered run.

---

## 9. Optimizer (`backend/optimizer`) & Independent Assurance (`backend/assurance`)

### 9.1 CP-SAT Solver Engineering Rules (Member 2)

1. **Native Packaging & Java 25 JNI Safety:** `backend/service/pom.xml` declares `<requiresUnpack>` on `ortools-java` and OS native artifacts inside `spring-boot-maven-plugin`. `NativeLoader` runs strictly inside `@Profile("solve-worker")` (or explicit unit-test bootstrap), ensuring `api` pods never load JNI binaries. Pass `--enable-native-access=ALL-UNNAMED` to `solve-worker` runtime JVM args and optimizer Surefire test args (required cleanly under Java 25 JEP 472).
2. **Modeling Pattern:**
   - Each eligible `(task, candidateWindow)` uses `OptionalIntervalVar` tied to a boolean presence literal.
   - Track/line exclusivity and heavy-machine spatial clearances use `NoOverlap` / disjunctive constraints; crew & machine fleet pools use `Cumulative` constraints.
   - OHE Elementary Section power blocks and S&T Disconnection intervals are modeled as linked boolean/interval variables activated whenever any scheduled task in their footprint requires them — naturally incentivizing cross-departmental bundling under a single power/traffic block!
3. **Lexicographic Staged Optimization:** Optimize stages in owner-approved order (Stage 1: mandatory/criticality completion -> Stage 2: unavailability/occupation -> Stage 3: train service impact -> Stage 4: bundling/fragmentation). After Stage $k$, add a hard bound preserving Stage $k$'s attained value (within approved tolerance if configured) before optimizing Stage $k+1$. Record per-stage status (`OPTIMAL` vs `FEASIBLE`); report overall `OPTIMAL` **only** if every stage proved optimal.
4. **Infeasibility Diagnostics:** Normal solves run multi-threaded (`num_search_workers = configuredWorkers`). Only if the model returns `INFEASIBLE` AND budget remains, run a bounded diagnostic pass with **`num_search_workers = 1`** and `solveWithAssumptions()` over task/rule enforcement literals to extract `sufficientAssumptionsForInfeasibility()`. Map verified literal IDs to structured conflict codes; never invent prose when the cause is unproven (`UNKNOWN`).

### 9.2 Independent Validator Engineering Rules (Member 5)

- Implemented in `backend/assurance` using plain deterministic interval/graph/resource sweeps directly over `PlanningSnapshot` + `PlanCandidate` + `PolicyCatalogue`.
- **Zero shared constraint-evaluation code with `optimizer`.** Verified automatically on every PR by ArchUnit.
- Re-evaluates:
  - Policy validity (`APPROVED` in `prod`, non-expired effective dates, hash integrity);
  - Source freshness & absence of unresolved quarantine blockers on scheduled tasks;
  - Track/line & spatial chainage overlap against work compatibility matrix;
  - OHE Elementary Section power-block & S&T Disconnection coverage + energization/reconnection buffers;
  - Timetable train-path & existing BDMS block clearance;
  - Departmental crew, machine, and tower-wagon capacity calendars;
  - Task dependency/precedence ordering and due-window compliance.
- Outputs `ValidationReport` with per-rule `PASS | FAIL | UNKNOWN`, rule IDs, policy version, validator build version, and exact offending task/interval evidence.

---

## 10. Security, Observability & Local Development Stack

### 10.1 Security Controls

- **Authentication:** OIDC JWT resource server in Spring Security; no local password table or hardcoded admin accounts in production.
- **Authorization:** Method- and use-case-level enforcement checking `(role, division/corridor scope, department scope)`. Approval checks `approverUserId != revisionCreatorUserId`.
- **Redacted Logging:** Structured JSON logs include `correlation_id`, `job_id`, `snapshot_id`, `plan_id`, `revision_id`, `actor_subject_hash`, and `outcome`. Tokens, secrets, staff PII, and raw source payloads are strictly forbidden in logs.
- **Secrets:** Injected at runtime via environment variables / platform secret store (`BLOCKPLANNER_*`). Zero secrets in repo, fixtures, or AI prompts.

### 10.2 Health & Telemetry

- Split Actuator/Kubernetes probes:
  - `/actuator/health/liveness` — JVM process alive.
  - `/actuator/health/readiness` — PostgreSQL reachable + Flyway current + (in `solve-worker`) OR-Tools native library verified + `StartupSafetyGuard` passed.
  - `/api/v1/system/source-health` (authenticated) — per-source last import watermark & freshness lag (never conflated with pod liveness!).

### 10.3 Local Development Stack (`infra/local/docker-compose.yml` — Owned by M5)

Every team member runs one command (`docker compose -f infra/local/docker-compose.yml up -d`) to get:
1. **PostgreSQL 18** (`postgres:18`, volume mounted at `/var/lib/postgresql`, pre-configured DB `blockplanner` for M3 & M5 integration tests).
2. **Mock OIDC Provider** (local Keycloak or lightweight OIDC issuer pre-seeded with role test tokens: `data_steward`, `dept_planner`, `corridor_planner`, `approver`, `safety_reviewer`, `auditor` — strictly disabled in `prod`).
3. **Prism OpenAPI Mock Server** (serves `contracts/api/openapi.yaml` on `http://localhost:4010` so **Member 4 builds and tests the entire frontend in parallel from Day 3 without waiting for Member 3's backend**).

---

## 11. Failure Modes & Fail-Closed Behavior

| Failure Mode | Deterministic System Behavior |
|---|---|
| `prod` booted with reference policy, test fixtures, or dev auth | `StartupSafetyGuard` aborts boot immediately with exit code != 0. |
| Source timeout / unreachable | Retry up to configured bound; retain prior revision marked stale; UI and API surface `STALE_SOURCE`; blocks production approval if beyond freshness SLA. |
| Unmapped asset / ambiguous location | Quarantine row in `quarantined_records`; surface to Data Steward; affected task cannot enter an approvable plan. |
| Expired or unsigned policy | Reject solve/approval with `POLICY_UNAPPROVED` or `POLICY_EXPIRED`. |
| CP-SAT returns `INFEASIBLE` | Run optional bounded single-worker assumptions check; persist `INFEASIBLE` + verified conflict IDs; never fabricate a fallback unsafe plan. |
| CP-SAT hits time/memory budget | Persist best validated incumbent as `FEASIBLE` (with gap/bounds) or `UNKNOWN` if none found; never label `OPTIMAL`. |
| `solve-worker` crashes mid-run | Lease expires; another worker reclaims with incremented `lease_version` on the identical immutable snapshot; zombie write is rejected by lease fence. |
| Independent validator fails or throws error | Fail closed — persist diagnostic, set revision `UNAPPROVABLE`, block approval/export/handoff. |
| Creator attempts to approve own revision | Reject with `403 SEPARATION_OF_DUTIES_VIOLATION` and write audit event. |
| Handoff requested before external signoff | Reject with `503 HANDOFF_DISABLED`; plan remains `APPROVED` and downloadable via export packet. |
