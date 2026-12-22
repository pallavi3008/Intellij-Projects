# RAILSETU — SIH26027 Integrated Railway Maintenance Block Planner

**AI-Powered Automatic Block Planning to Maximize Asset Availability for Train Operations on Indian Railways**

RAILSETU coordinates maintenance block planning across **Engineering (Track — TMS)**, **Signal & Telecommunication (S&T — SMMS)**, and **Traction Distribution (TRD — TDMS)** alongside **Control Office Application (COA)** timetables/freight forecasts and **Block & Disconnection Management System (BDMS)** commitments. It produces feasible, independently validated, auditable **weekly and monthly integrated maintenance block plans** honoring Indian Railways dual topology (Traffic/Signaling Block Sections + 25 kV AC OHE Elementary Sections + S&T Interlocking Zones).

---

## Core Architecture & Safety Principles

1. **Modular Monolith with Role-Separated Runtime:** Single Maven multi-module backend (`contracts`, `ingestion`, `optimizer`, `assurance`, `service`) deployed with role isolation (`api`, `ingest-worker`, `solve-worker`, disabled `handoff-worker`).
2. **Optimizer / Assurance Firewall:** `backend/optimizer` (Google OR-Tools CP-SAT) proposes schedules; `backend/assurance` independently recomputes every hard safety rule from the frozen `PlanningSnapshot` and versioned `PolicyCatalogue` with **zero imports from `optimizer`** (enforced via ArchUnit + Maven Enforcer).
3. **Two-Mode Operational Safety Isolation:**
   - **Reference Mode (`dev`, `sit-sandbox`):** Runs end-to-end against sanitized, fictional fixtures (`data/test-fixtures/`) and `REFERENCE_UNAPPROVED` policies, visibly watermarked `NON_PRODUCTION_REFERENCE`.
   - **Production Mode (`prod`):** Fails closed at startup if test fixtures, local dev auth, or unapproved/expired policies are active.
4. **Human Authority Boundary:** Decision-support system only — never grants live blocks or operates signaling/traction equipment. External handoff stays disabled (`503 HANDOFF_DISABLED`) unless explicitly enabled by signed deployment authorization.
5. **No LLM in Critical Path:** No generative AI selects safety rules, modifies schedules, approves plans, or invents unassigned-task prose (`UNKNOWN` is reported honestly when unproven).

---

## Locked Technology Stack

| Layer | Version / Standard |
|---|---|
| **JVM** | Java 25 LTS (`--release 25`, `record`s, sealed interfaces, JSpecify `1.0.1` `@NullMarked`) |
| **Backend** | Spring Boot `4.2.0` (Spring Framework `7.1.x`, Jakarta EE 11) + Jackson 3 (`tools.jackson.core:jackson-databind` `3.1.8`) |
| **Optimization** | Google OR-Tools CP-SAT Java `9.15.6755` (`--enable-native-access=ALL-UNNAMED` in `solve-worker` / optimizer tests) |
| **Database** | PostgreSQL 18 + Flyway `12.11.0` (`spring-boot-starter-flyway` + `flyway-database-postgresql`) |
| **API Contract** | OpenAPI 3.1 (`contracts/api/openapi.yaml`) + Prism mock server |
| **Frontend** | Node.js 26 LTS, React `19.3.1`, Vite `8.4.1`, TypeScript `7.0.2`, `openapi-typescript` `7.13.0`, `openapi-fetch` `0.17.0` |
| **Verification** | JUnit Jupiter, Testcontainers `2.0.5`, ArchUnit `1.5.1`, Vitest `5.1.2`, Playwright `1.65.2` |

---

## Repository Layout & Team Ownership

Exclusive path ownership is enforced by [`CODEOWNERS`](./CODEOWNERS) and [`AGENTS.md`](./AGENTS.md):

| Role | Responsibility | Exclusively Owned Paths |
|---|---|---|
| **Member 1** | Canonical Domain Contracts, Fixtures & Source Ingestion | `backend/contracts/**`, `backend/ingestion/**`, `contracts/domain/**`, `data/test-fixtures/**`, `docs/data-dictionary.md`, `docs/source-mapping.md` |
| **Member 2** | Java CP-SAT Optimization Engine & Benchmarks | `backend/optimizer/**`, `docs/optimization-model.md`, `qa/optimizer-benchmarks/**` |
| **Member 3** | Root Config, Parent Maven BOM, Spring Boot Service & Public API | Root config, `backend/pom.xml`, `backend/service/**`, `contracts/api/**`, `docs/01_*`–`04_*`, `docs/api-contract.md` |
| **Member 4** | Planner Web Application | `frontend/**` *(regenerate `frontend/src/api/generated/**` via script only)* |
| **Member 5** | Independent Assurance, Policy Catalogue, Cross-Module QA & Infra | `contracts/policy/**`, `backend/assurance/**`, `qa/contracts/**`, `qa/integration/**`, `qa/security/**`, `qa/performance/**`, `infra/**`, `.github/workflows/**`, `docs/safety-assurance.md`, `docs/operations-runbook.md`, `docs/release-checklist.md` |

---

## Project Documentation

- [Engineering & AI Guardrails (`AGENTS.md`)](./AGENTS.md)
- [Path Ownership (`CODEOWNERS`)](./CODEOWNERS)
- [Production PRD](./docs/01_SIH26027_Production_PRD.md)
- [System & Codebase Architecture](./docs/02_SIH26027_System_and_Codebase_Architecture.md)
- [Parallel Implementation & AI Execution Plan](./docs/03_SIH26027_Parallel_Implementation_and_AI_Execution_Plan.md)
- [48-Hour Parallel Sprint Execution Plan](./docs/04_SIH26027_48Hour_Sprint_Execution_Plan.md)
- [Canonical Data Dictionary](./docs/data-dictionary.md) *(Member 1 branch)*
- [Source System Mapping Specification](./docs/source-mapping.md) *(Member 1 branch)*

---

## Local Verification Commands

### Prerequisites
- **Java 25 LTS** (Eclipse Temurin / OpenJDK 25)
- **Maven 3.9+** (or `./mvnw` once parent reactor bootstrap merges)
- **Node.js 26 LTS** (min `22.19+`)
- **Docker** (PostgreSQL 18 + Prism OpenAPI mock)

### Full Backend & Frontend Checks (after Gate 0 parent reactor setup)
```bash
# Backend multi-module verification
./mvnw verify

# Targeted Member 1 module verification
./mvnw -pl backend/contracts,backend/ingestion verify

# Frontend checks
cd frontend && npm run lint && npm run typecheck && npm test
```

### Standalone Member 1 Verification (before parent `backend/pom.xml` merges)
```bash
mvn -f backend/contracts/pom.xml install
mvn -f backend/ingestion/pom.xml verify
```

---

## Contributing & Safety Rules

- Cut feature branches using role-based names with **zero personal names** (e.g., `feat/m1-contracts-and-ingestion`).
- Never push directly to `main`; verify `git diff --name-only origin/main` stays strictly inside your assigned path allowlist before opening a PR.
- Never commit credentials, tokens, local build artifacts (`target/`), staff PII, or live railway operational data.
