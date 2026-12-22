# RAILSETU (SIH26027) Public REST API Contract Guide

**Contract Sources of Truth:**
- OpenAPI 3.1 Specification: [openapi.yaml](../contracts/api/openapi.yaml)
- Error Catalogue (RFC 9457): [errors.yaml](../contracts/api/errors.yaml)
- Architecture & PRD: [02_SIH26027_System_and_Codebase_Architecture.md](./02_SIH26027_System_and_Codebase_Architecture.md) | [01_SIH26027_Production_PRD.md](./01_SIH26027_Production_PRD.md)

---

## 1. Base Path, Serialization & Identifiers

- **Base Path:** `/api/v1` (served locally via Spring Boot at `http://localhost:8080/api/v1` or via Prism OpenAPI mock at `http://localhost:4010/api/v1`).
- **Naming Convention:** All JSON request/response payloads use `snake_case`.
- **Stable Identifiers:**
  - Generated entities (`job_id`, `snapshot_id`, `plan_id`, `revision_id`, `review_id`, `validation_run_id`, `quarantine_id`, `mapping_id`, `outbox_event_id`) use `UUID` strings (`format: uuid`).
  - Domain/master codes (`corridor_code`, `division_code`, `section_id`, `elementary_section_id`, `policy_id`) use uppercase alphanumeric/hyphen/underscore identifiers (`^[A-Z0-9_-]{2,64}$`).
- **Timezone-Aware Timestamps:**
  - All API timestamps are serialized as explicit **UTC RFC 3339 `date-time`** strings (`*_utc`, e.g., `2026-12-08T09:30:00Z`).
  - Planning snapshots, corridors, and plan revisions pair UTC timestamps with an explicit IANA `source_timezone` field (e.g., `Asia/Kolkata`) so UI and audit exports never rely on implicit server local time.

---

## 2. Operational Mode, Authentication & Safety Boundaries

- **Two-Mode Operational Stamp:**
  - In `dev` and `sit-sandbox`, every response includes `X-BlockPlanner-Mode: NON_PRODUCTION_REFERENCE` and response bodies carry `mode: NON_PRODUCTION_REFERENCE`. All examples in `openapi.yaml` are strictly fictional reference placeholders (`CORR-REF-W1`, `STN-ALPHA`, etc.).
  - In `prod`, unapproved policies (`REFERENCE_UNAPPROVED`) are filtered out/rejected (`422 POLICY_UNAPPROVED`), and startup guards fail closed on non-production adapters or auth beans.
- **Authentication & Scope Enforcement:**
  - Every `/api/v1` endpoint except `/system/health/liveness` and `/system/health/readiness` requires a Bearer JWT issued by the configured OIDC provider (`securitySchemes.bearerAuth`).
  - Missing or invalid tokens return `401 UNAUTHORIZED`.
  - Role mismatches, division/corridor scope violations, or department restrictions return `403 ROLE_NOT_ALLOWED`.
  - Self-approval of a revision by its creator returns `403 SEPARATION_OF_DUTIES_VIOLATION`.
- **Safety Decisions Outside the API:**
  - Hard railway rules, buffers, compatibility rules, and objective order are loaded dynamically from the versioned `PolicyCatalogue` and evaluated independently by `backend/assurance`; no safety thresholds are embedded in the API contract.
  - Downstream handoff (`POST /api/v1/plans/{planId}/handoffs`) stays disabled (`503 HANDOFF_DISABLED`) unless explicitly enabled by signed deployment configuration.

---

## 3. Error Structure (RFC 9457 `ProblemDetail`)

All `4xx` and `5xx` error responses return `Content-Type: application/problem+json` conforming to RFC 9457:

```json
{
  "type": "https://railsetu.sih26027.example/errors/validation-failed",
  "title": "Independent Plan Validation Failed",
  "status": 422,
  "detail": "Revision failed independent assurance rule evaluation; see validation findings.",
  "instance": "/api/v1/plans/019501a2-7b3c-7000-8000-000000000300/reviews",
  "error_code": "VALIDATION_FAILED",
  "correlation_id": "019501a2-7b3c-7000-8000-000000000015",
  "timestamp_utc": "2026-12-08T09:31:10Z",
  "field_errors": []
}
```

### Stable Error Codes (`contracts/api/errors.yaml`)

| Error Code | HTTP Status | Retryable | Meaning |
|---|---|---|---|
| `INVALID_INPUT` | `400` | No | Schema, header, or parameter validation failure (includes `field_errors`). |
| `UNAUTHORIZED` | `401` | No | Missing, expired, or invalid OIDC bearer JWT. |
| `ROLE_NOT_ALLOWED` | `403` | No | Actor lacks required RBAC role or division/corridor/department scope. |
| `SEPARATION_OF_DUTIES_VIOLATION` | `403` | No | Actor attempted to approve a revision they created or last edited. |
| `RESOURCE_NOT_FOUND` | `404` | No | Resource does not exist or is outside authorized scope. |
| `IDEMPOTENCY_CONFLICT` | `409` | No | Same `Idempotency-Key` reused with a different request payload hash. |
| `STALE_REVISION` | `409` | No | `If-Match` ETag or `parent_revision_id` has been superseded by a newer revision. |
| `STALE_SOURCE` | `409` | No | Required source data exceeds the policy freshness SLA. |
| `APPROVAL_REQUIRED` | `409` | No | Action requires the target revision to be in `APPROVED` status. |
| `MAPPING_REQUIRED` | `422` | No | Required external-to-canonical ID mappings remain unresolved in quarantine. |
| `POLICY_UNAPPROVED` | `422` | No | Policy tier is `REFERENCE_UNAPPROVED` (disallowed in `prod`) or failed signature check. |
| `POLICY_EXPIRED` | `422` | No | Policy effective window (`effective_from_utc..effective_to_utc`) has expired. |
| `MODEL_INVALID` | `422` | No | Domain bounds or solver model structure failed validation. |
| `INFEASIBLE` | `422` | No | No schedule satisfies all mandatory tasks and hard safety rules. |
| `SOLVER_LIMIT` | `422` | Yes | Solver exhausted budget without finding a feasible incumbent (`UNKNOWN`). |
| `VALIDATION_FAILED` | `422` | No | Independent assurance validator returned `FAILED` or `UNKNOWN`. |
| `HANDOFF_REJECTED` | `502` | No | Authorized downstream endpoint rejected the handoff payload. |
| `HANDOFF_DISABLED` | `503` | No | External handoff is disabled by default safety configuration. |
| `SOURCE_UNAVAILABLE` | `503` | Yes | Upstream source connector unreachable; prior validated revision retained. |

---

## 4. Pagination & Filtering

Collection endpoints (`GET /corridors`, `GET /policies`, `GET /import-jobs/{jobId}/quarantine`, `GET /planning-snapshots`, `GET /plans`, `GET /plans/{planId}/revisions`) use zero-based page pagination:

- **Query Parameters:** `page` (integer, default `0`, min `0`) and `size` (integer, default `20`, min `1`, max `200`).
- **Response Envelope:**
  - `mode`: `NON_PRODUCTION_REFERENCE` or `PRODUCTION`
  - `page`, `size`, `total_elements`, `total_pages`
  - `items`: array of resource summaries/records
- **Filtering:** Endpoints expose explicit domain filters (`corridor_code`, `division_code`, `horizon`, `tier`, `freshness_status`, `review_status`, `resolution_status`, `is_what_if`). Server-side division/corridor claims are always enforced in addition to user-supplied filters.

---

## 5. Idempotency (`Idempotency-Key`)

- **Required Header:** `POST /import-jobs`, `POST /planning-snapshots`, `POST /planning-snapshots/{snapshotId}/what-if`, `POST /plan-jobs`, and `POST /plans/{planId}/handoffs` require `Idempotency-Key` (1–128 characters, e.g., client-generated UUID).
- **Optional Header:** Supported on `POST /mappings/resolve`, `POST /plans/{planId}/revisions`, and `POST /plans/{planId}/reviews`.
- **Replay & Conflict Semantics:**
  - Replaying an identical request (`method` + `path` + canonical SHA-256 of request body) with the same `Idempotency-Key` returns the original recorded status code and response body without executing duplicate side effects.
  - Reusing an existing `Idempotency-Key` with a different request payload or endpoint returns `409 Conflict` (`IDEMPOTENCY_CONFLICT`).

---

## 6. Asynchronous Job Polling, `Retry-After` & Cancellation

Long-running operations never block HTTP request threads or hold open database transactions:

1. **Submit Job:** `POST /api/v1/import-jobs` and `POST /api/v1/plan-jobs` return `202 Accepted` with `job_id`, initial status `QUEUED`, and a `Retry-After` header (whole seconds).
2. **Poll Status:** Clients poll `GET /api/v1/import-jobs/{jobId}` or `GET /api/v1/plan-jobs/{jobId}` honoring the `Retry-After` header whenever `status` is `QUEUED` or `RUNNING`.
3. **Honest Solver Terminal States:**
   - `OPTIMAL`: Optimality proven across all configured lexicographic stages.
   - `FEASIBLE`: Validated feasible incumbent found within budget (`optimality_gap_percent` populated).
   - `INFEASIBLE`: Proven infeasible; inspect diagnostics on the job/validation evidence.
   - `UNKNOWN`: Budget reached without a proven incumbent (never mislabeled as `INFEASIBLE`).
   - `MODEL_INVALID`, `CANCELLED`, `FAILED`: Structural error, cooperative cancellation, or unexpected execution failure.
4. **Cooperative Cancellation:** `POST /api/v1/plan-jobs/{jobId}/cancel` sets the DB cancellation flag (`cancel_requested = true`) and returns `202 Accepted`; the leasing `solve-worker` heartbeat loop triggers `CpSolver.stopSearch()` cleanly without `Thread.interrupt()`.

---

## 7. ETags, Caching & Optimistic Concurrency

- **Immutable Reads:** `GET /api/v1/planning-snapshots/{snapshotId}` and `GET /api/v1/plans/{planId}/revisions/{revisionNumber}` return a strong `ETag` (`"<sha256_content_hash>"`) and `Cache-Control: private, max-age=300, immutable`. Clients may send `If-None-Match` to receive `304 Not Modified`.
- **Optimistic Concurrency on Revisions:** `POST /api/v1/plans/{planId}/revisions` creates a new immutable child revision linked to `parent_revision_id` and accepts `If-Match`. If the head revision has advanced, the server rejects the request with `409 Conflict` (`STALE_REVISION`).

---

## 8. Endpoint Inventory (`/api/v1`)

| Domain | Method & Path | Summary |
|---|---|---|
| **Corridors** | `GET /api/v1/corridors` | List authorized corridors, block sections, and OHE elementary sections |
| **Policies** | `GET /api/v1/policies` | List versioned policy catalogues (`APPROVED` vs `REFERENCE_UNAPPROVED`) |
| **Imports** | `POST /api/v1/import-jobs` | Queue isolated source import (`TMS`/`SMMS`/`TDMS`/`COA`/`BDMS`) |
| **Imports** | `GET /api/v1/import-jobs/{jobId}` | Poll import status, counts, source revision, freshness lag |
| **Imports** | `GET /api/v1/import-jobs/{jobId}/quarantine` | List quarantined rows with actionable error codes and field paths |
| **Imports** | `POST /api/v1/mappings/resolve` | Submit effective-dated external-to-canonical ID mapping resolution |
| **Snapshots** | `POST /api/v1/planning-snapshots` | Freeze immutable planning snapshot with source revisions & SHA-256 hash |
| **Snapshots** | `GET /api/v1/planning-snapshots` | List snapshots by corridor, horizon, and freshness state |
| **Snapshots** | `GET /api/v1/planning-snapshots/{snapshotId}` | Inspect full immutable snapshot lineage (`ETag` / `If-None-Match`) |
| **What-If** | `POST /api/v1/planning-snapshots/{snapshotId}/what-if` | Derive bounded immutable what-if snapshot from existing snapshot |
| **Plan Jobs** | `POST /api/v1/plan-jobs` | Queue weekly/monthly solve (or atomic what-if solve via `what_if_overrides`) |
| **Plan Jobs** | `GET /api/v1/plan-jobs/{jobId}` | Poll solve progress, solver status, optimality gap, and revision IDs |
| **Plan Jobs** | `POST /api/v1/plan-jobs/{jobId}/cancel` | Cooperatively cancel queued or running solve job |
| **Plans** | `GET /api/v1/plans` | List plans by corridor, horizon, and review status |
| **Plans** | `GET /api/v1/plans/{planId}` | Read plan metadata + explicit `revision_number` / `revision_id` |
| **Plans** | `GET /api/v1/plans/{planId}/revisions` | List append-only revision lineage |
| **Plans** | `GET /api/v1/plans/{planId}/revisions/{revisionNumber}` | Retrieve full revision assignments, couplings, validation report, baseline |
| **Plans** | `POST /api/v1/plans/{planId}/revisions` | Submit manual adjustment creating new immutable child revision |
| **Compare** | `GET /api/v1/plans/compare?leftRevisionId=...&rightRevisionId=...` | Side-by-side comparison of two revisions or what-if scenarios |
| **Reviews** | `POST /api/v1/plans/{planId}/reviews` | Submit `APPROVE`, `REJECT`, or `REQUEST_REVISION` (SoD + validation gated) |
| **Exports** | `GET /api/v1/plans/{planId}/exports/{format}` | Download auditable `json` or `csv` review packet |
| **Handoffs** | `POST /api/v1/plans/{planId}/handoffs` | Downstream delivery request (`503 HANDOFF_DISABLED` by default) |
| **Health** | `GET /api/v1/system/health/liveness` | Unauthenticated process liveness probe (Actuator alias: `/actuator/health/liveness`) |
| **Health** | `GET /api/v1/system/health/readiness` | Unauthenticated DB/Flyway/SafetyGuard/JNI readiness probe (`/actuator/health/readiness`) |
| **Health** | `GET /api/v1/system/source-health` | Authenticated per-source import watermark and freshness lag telemetry |
