# SIH26027 Repository AI & Engineering Guardrails

This file applies to **every contributor and every AI coding session** working in this repository. Before making any edit, read your assigned section of [docs/03_SIH26027_Parallel_Implementation_and_AI_Execution_Plan.md](./docs/03_SIH26027_Parallel_Implementation_and_AI_Execution_Plan.md) and confirm your **exclusive path allowlist**.

---

## 1. Non-Negotiable Safety & Architecture Rules

1. **Exclusive Path Editing:** Edit **only** paths assigned to your active Member role (see Section 3). Never modify `backend/pom.xml`, `backend/contracts/**`, `contracts/api/**`, `contracts/policy/**`, or another member's module during a feature task. Propose shared changes via a Contract Change Request (CCR).
2. **Optimizer / Assurance Firewall:** `backend/assurance` must **NEVER** import any class from `in.railways.blockplanner.optimizer.*`, never call solver constraint builders, and never treat `SolverStatus` as proof of safety.
3. **Pure Contracts:** `backend/contracts` must **NEVER** import Spring (`org.springframework.*`), JPA (`jakarta.persistence.*`), or OR-Tools (`com.google.ortools.*`).
4. **No Hardcoded Railway Policy Values:** Never embed safety buffers, clearances, compatibility matrices, or objective weights as Java/TypeScript constants. Load all rules from the versioned `PolicyCatalogue`.
5. **Two-Mode Safety Isolation:**
   - Any reference fixture adapter or local mock auth bean **must** be restricted via `@Profile("!prod")`.
   - Any non-production policy bundle **must** carry `tier = REFERENCE_UNAPPROVED`.
   - `prod` boot must fail closed if test fixtures, local auth, or unapproved/expired policies are active.
6. **Human Authority Boundary:** This system recommends and validates plans; it never issues live blocks or commands signaling/traction equipment. External handoff stays disabled (`503 HANDOFF_DISABLED`) unless explicitly enabled by signed deployment config.
7. **No LLM in Critical Path:** No generative AI call may choose safety rules, alter schedules, approve plans, or invent explanations for unscheduled tasks (use `UNKNOWN` when unproven).
8. **Zero Secrets or Real Data:** Never commit or paste credentials, tokens, staff PII, or live railway operational dumps into code, fixtures, logs, or AI prompts.

---

## 2. Locked Stack & Anti-Hallucination Rules

| Technology | Mandatory Usage in This Repo | Do NOT Generate |
|---|---|---|
| **Java 25 LTS** | `--release 25`, `record`s, sealed interfaces, `Instant` + `ZoneId`, JSpecify `1.0.1` `@NullMarked`. | Mutable POJO boilerplate or naive `LocalDateTime` without timezone. |
| **Spring Boot `4.2.0`** | Spring Framework 7.1.x / Jakarta EE 11 modular starters. | Spring Boot 3 / `javax.*` patterns. |
| **Jackson 3 (`3.1.8`)** | `tools.jackson.core:jackson-databind` + `JsonMapper` (`com.fasterxml.jackson.annotation.*` for annotations). | `com.fasterxml.jackson.databind.ObjectMapper`. |
| **Flyway (`12.11.0`)** | Explicit `spring-boot-starter-flyway` + `flyway-database-postgresql`; forward-only `V001__...sql`. | Bare `flyway-core` expecting legacy auto-config; destructive in-place edits of old migrations. |
| **Spring HTTP & Tests** | `RestClient`, `RestTestClient`, `@MockitoBean`, `@MockitoSpyBean`, Testcontainers `2.0.5`. | Deprecated `RestTemplate`, `TestRestTemplate`, removed `@MockBean` / `@SpyBean`. |
| **OR-Tools CP-SAT `9.15.6755`** | Load `Loader.loadNativeLibraries()` only in `@Profile("solve-worker")` (and optimizer tests) with JVM flag `--enable-native-access=ALL-UNNAMED`; keep `<requiresUnpack>` in `backend/service/pom.xml`; cancel via external thread `CpSolver.stopSearch()`; run `solveWithAssumptions()` only with `num_search_workers = 1`. | Global JNI load in `api` role; `Thread.interrupt()` cancellation; multi-worker assumption calls. |
| **PostgreSQL 18** | `SELECT ... FOR UPDATE SKIP LOCKED` + `lease_version` fencing; keep solves outside DB transactions; mount Docker volume at `/var/lib/postgresql` (not `/var/lib/postgresql/data`). | Unfenced polling `SELECT` + `UPDATE`; holding transactions open during CP-SAT solves; legacy PG17 volume path. |
| **Frontend (`Node 26 LTS`)** | React `19.3.1`, Vite `8.4.1`, TypeScript `7.0.2`; regenerate `frontend/src/api/generated/**` via `openapi-typescript` `7.13.0` + `openapi-fetch` `0.17.0` from `contracts/api/openapi.yaml`. | Hand-editing generated TypeScript files or inventing client-only API fields. |

---

## 3. Exclusive Path Ownership Summary

| Role | Exclusively Owned Paths |
|---|---|
| **Member 1** | `backend/contracts/**`, `backend/ingestion/**`, `contracts/domain/**`, `data/test-fixtures/**`, `docs/data-dictionary.md`, `docs/source-mapping.md` |
| **Member 2** | `backend/optimizer/**`, `docs/optimization-model.md`, `qa/optimizer-benchmarks/**` |
| **Member 3** | Root config (`README.md`, `AGENTS.md`, `CODEOWNERS`, `.editorconfig`, `.gitignore`, `.gitattributes`), `backend/pom.xml`, `backend/service/**`, `contracts/api/**`, `docs/01_*`, `docs/02_*`, `docs/03_*`, `docs/api-contract.md` |
| **Member 4** | `frontend/**` *(regenerate `frontend/src/api/generated/**` via script only)* |
| **Member 5** | `contracts/policy/policy.schema.json`, `backend/assurance/**`, `qa/contracts/**`, `qa/integration/**`, `qa/security/**`, `qa/performance/**`, `infra/**`, `.github/workflows/**`, `docs/safety-assurance.md`, `docs/operations-runbook.md`, `docs/release-checklist.md` |

---

## 4. Mandatory Verification Before Ending Any AI Session

1. Run targeted tests for the modified module (`./mvnw -pl <module> verify` or `cd frontend && npm run lint && npm run typecheck && npm test`).
2. Run `git diff --name-only origin/main` and confirm **zero files outside your active Member allowlist** were touched.
3. Confirm no hardcoded railway safety thresholds, secrets, or personal identifiers were introduced.
