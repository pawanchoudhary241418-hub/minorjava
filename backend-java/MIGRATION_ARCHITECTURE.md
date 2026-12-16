# Udyam Setu — Backend Migration Analysis & Target Architecture

## 1. Executive Summary & Environment Observations

- **Frontend Stack**: Although the migration brief references React.js, the actual repository frontend is a standalone HTML, Tailwind CSS v3, and vanilla JavaScript application (`frontend.html.html` and `frontend/*.js`, served by `frontend/serve_frontend.py` in development and `backend/app/production_frontend.py` in production). No React.js source code is present. The frontend will be preserved completely unchanged.
- **Database**: The existing Python FastAPI backend targets PostgreSQL (`psycopg` + Alembic across 7 migrations, 11 tables). No `.env` or local SQLite/PostgreSQL database file is present in the workspace. On the local Windows host, Java 21.0.8 LTS, Apache Maven 3.9.6, Python 3.12.10, and MySQL Server 8.0.46 (`127.0.0.1:3306`) are installed.
- **Architecture Decision**: A **layered Spring Boot Modular Monolith** (in `backend-java/`) is selected over distributed microservices because the domain consists of 11 tightly coupled relational tables and shared transactions (~3,800 lines of Python), while external Gemini AI calls are isolated behind a clean REST client (`TextGenerationProvider`).
- **Verified Build**: `backend-java/` builds and its existing health/context test passes with Java 21.0.8, Spring Boot 3.4.3, Maven 3.9.6, Flyway, H2 test mode, JPA, and MySQL runtime configuration.
- **Verified Seed Baseline**: the maintained JSON data contains 13 business categories, 22 business ideas, and 5 government-scheme records.
- **Database Observation**: no PostgreSQL/MySQL `.env`, database dump, or seed export is present in the workspace; no live runtime row counts can be claimed. The existing backend's MySQL intent is separate from the original PostgreSQL deployment.

---

## 2. Existing Project Architecture & Technology Stack

### Current Architecture Flow

```text
Browser (frontend.html.html + frontend/*.js)
  ├─ Dev: http://127.0.0.1:3001 (serve_frontend.py) ──► http://127.0.0.1:8001/api/v1/*
  └─ Prod: Same-origin HTTP server (production_frontend.py) ──► /api/v1/*
       │
       ▼
FastAPI (backend/app/main.py)
  ├─ Middleware: CORS, TrustedHost (prod), Security/CSP Headers, Rate Limiters
  ├─ Routes (/api/v1/*): 11 routers (42 endpoints including GET /)
  ├─ Dependencies: JWT + AuthSession DB validation, AI provider factory, rate limiters
  ├─ Services: Auth/Sessions, Business Catalog & Scoring, Market Evidence, Financial
  │            Calculators & Records, Schemes & 3-State Eligibility, Business Plans,
  │            Assistant, Support
  ├─ External AI: GeminiProvider (httpx -> generativelanguage.googleapis.com/v1beta)
  └─ Persistence: SQLAlchemy 2.x + Alembic ──► PostgreSQL
```

### Current Technology Stack

- **Frontend**: `frontend.html.html`, Tailwind CSS v3 (`frontend/assets/udyam.css`), vanilla JS (`frontend/api-client.js`, `auth.js`, `business-discovery.js`, `financial-calculators.js`, `financial-history.js`, `schemes.js`, `assistant.js`, `business-plans.js`, `support.js`, `dashboard.js`, `udyam-times*.js`).
- **Backend**: Python 3.12, FastAPI (`>=0.115`), Uvicorn, Pydantic v2 (`extra="forbid"`), Pydantic Settings, `phonenumbers`.
- **Auth & Security**: Argon2id (`pwdlib[argon2]`), HS256 JWT (`PyJWT`, `expires_in=600`), HttpOnly refresh cookie (`udyam_refresh`) + CSRF double-submit cookie (`udyam_csrf`), Origin & CSRF checks, in-memory `SlidingWindowRateLimiter`.
- **Data & AI**: SQLAlchemy 2.0, Psycopg 3, Alembic, seeded JSON (`business_catalog.json`, `government_schemes.json`), Google Gemini REST API (`gemini-3.5-flash-lite`).

### External Integrations and Data Sources

- **Google Gemini**: the optional `TextGenerationProvider` sends only server-side prompts to `generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` for assistant chat and business-plan narrative generation. API credentials are never returned to the frontend.
- **Official scheme sources**: government-scheme records contain official source URLs and verification metadata. Some records are explicitly marked `requires_verification`.
- **Static Udyam Times data**: multilingual editions, source reviews, budgets, localization, and agricultural intelligence are served from `frontend/assets/*.json` and static JavaScript, not from a FastAPI data table.
- **Source-attribution references**: Udyam Times references external sources such as Open-Meteo, Sanchi Dairy, data.gov.in, AGMARKNET, e-NAM, IMD, NDDB, DAHD, and the Department of Fisheries, but the inspected frontend loads its operational snapshots locally rather than calling all of those services live through the backend.
- **No additional backend SDK integrations**: apart from Gemini and database persistence, the inspected FastAPI application does not require a third-party SDK for the core API workflows.

---

## 3. Frontend-to-Backend Communication Flow

1. `frontend/api-client.js` exports `window.UdyamAPI` and routes local ports `3001`/`3002` to `http://127.0.0.1:8001/api/v1` (or same-origin `/api/v1` in production) with `credentials: "include"`.
2. Every `/api/v1/*` endpoint returns `{"success": true, "data": ...}`, except `POST /api/v1/auth/login` and `POST /api/v1/auth/refresh`, which return raw OAuth2 `TokenResponse` (`{"access_token", "token_type": "bearer", "expires_in": 600}`).
3. Errors return `{"success": false, "error": {"code", "message", "details?"}}` (`HTTP_ERROR`, `VALIDATION_ERROR` at HTTP 422, `RATE_LIMITED` at 429, `DATABASE_UNAVAILABLE` at 503, `INTERNAL_SERVER_ERROR` at 500).
4. `frontend/auth.js` stores the bearer token strictly in JS memory, triggers `POST /api/v1/auth/refresh` with `X-CSRF-Token` on expiry/401 (retrying once after 150ms on `409`), and verifies `expires_in === 600`.

---

## 4. Complete API Endpoint Inventory (42 Endpoints)

| Group | Method & Endpoint | Auth | Purpose |
| --- | --- | --- | --- |
| Root/Health | `GET /` | Public | Backend identity & version |
| Root/Health | `GET /api/v1/health` | Public | Service health & UTC timestamp |
| Root/Health | `GET /api/v1/health/db` | Public | Database `SELECT 1` readiness (`200` / `503`) |
| Auth | `POST /api/v1/auth/register` | Public | Register user (`201`, Argon2id, Indian E.164 phone) |
| Auth | `POST /api/v1/auth/login` | Public | Form-urlencoded OAuth2 login, sets refresh & CSRF cookies |
| Auth | `POST /api/v1/auth/refresh` | Cookie + CSRF + Origin | Rotate refresh session (`409` within 5s grace window) |
| Auth | `POST /api/v1/auth/logout` | Origin (+ CSRF) | Revoke session & clear auth cookies |
| Auth | `POST /api/v1/auth/change-password` | Bearer | Verify old password, update hash, revoke all sessions |
| Users | `GET /api/v1/users/me` | Bearer | Current user profile (`UserPublic`) |
| Users | `PUT /api/v1/users/me` | Bearer | Update `full_name`, `phone_number`, `preferred_language` |
| Users | `PATCH /api/v1/users/me/language` | Bearer | Update `preferred_language` (`en`/`hi`/`ur`/`mr`) |
| Businesses | `GET /api/v1/business-categories` | Public | List active business categories |
| Businesses | `GET /api/v1/businesses` | Public | Paginated & filtered catalog search |
| Businesses | `GET /api/v1/businesses/{business_id}` | Public | Single business idea detail |
| Businesses | `POST /api/v1/businesses/feasibility` | Public | Deterministic feasibility score + market evidence |
| Businesses | `POST /api/v1/businesses/recommendations` | Bearer | Ranked explainable business recommendations + weights |
| Businesses | `GET /api/v1/market-evidence` | Public | Source-attributed local market observations |
| Businesses | `POST /api/v1/businesses/saved` | Bearer | Bookmark business idea (`201` / `409` duplicate) |
| Businesses | `GET /api/v1/businesses/saved` | Bearer | List user's saved ideas |
| Businesses | `DELETE /api/v1/businesses/saved/{business_id}` | Bearer | Remove saved idea |
| Calculators | `POST /api/v1/calculators/investment` | Optional Bearer | Startup investment total (+ optional history save) |
| Calculators | `POST /api/v1/calculators/profit` | Optional Bearer | Monthly revenue, expenses, net profit |
| Calculators | `POST /api/v1/calculators/emi` | Optional Bearer | Reducing-balance EMI, repayment, total interest |
| Calculators | `POST /api/v1/calculators/break-even` | Optional Bearer | Contribution, exact & whole-unit break-even |
| History | `GET /api/v1/financial-history` | Bearer | Paginated saved financial calculations |
| History | `GET /api/v1/financial-history/{record_id}` | Bearer | Saved calculation detail |
| History | `DELETE /api/v1/financial-history/{record_id}` | Bearer | Delete saved calculation |
| Schemes | `GET /api/v1/schemes` | Public | Paginated active government schemes |
| Schemes | `POST /api/v1/schemes/recommend` | Public | Relevance scoring + 3-state (`PASS`/`FAIL`/`UNKNOWN`) rules |
| Schemes | `GET /api/v1/schemes/{scheme_id}` | Public | Scheme details by UUID or slug |
| Assistant | `POST /api/v1/assistant/chat` | Bearer + Rate Limit | Multilingual Gemini Q&A + optional deterministic calc context |
| Business Plans | `POST /api/v1/business-plans/generate` | Bearer + Rate Limit | AI narrative + deterministic financial/scheme assembly |
| Business Plans | `POST /api/v1/business-plans` | Bearer | Save validated manual business plan (`201`) |
| Business Plans | `GET /api/v1/business-plans` | Bearer | Paginated user business plans |
| Business Plans | `GET /api/v1/business-plans/{plan_id}` | Bearer | Get owned business plan |
| Business Plans | `PUT /api/v1/business-plans/{plan_id}` | Bearer | Update owned business plan |
| Business Plans | `DELETE /api/v1/business-plans/{plan_id}` | Bearer | Delete owned business plan |
| Support | `POST /api/v1/support/tickets` | Bearer | Submit ticket (`UDY-YYYY-NNNNN`) + initial activity |
| Support | `GET /api/v1/support/tickets` | Bearer | List user's tickets (optional `reference` filter) |
| Support | `GET /api/v1/support/tickets/{reference_number}` | Bearer | Get owned ticket detail + activities |
| Support | `GET /api/v1/support/admin/tickets` | Bearer + Admin Email | List/filter all tickets |
| Support | `PATCH /api/v1/support/admin/tickets/{reference_number}` | Bearer + Admin Email | Update status/priority/admin response |
| Dashboard | `GET /api/v1/dashboard/summary` | Bearer | Counts, recent/updated plans, calculations, activity feed |

---

## 5. Existing Database Schema (11 Tables)

Defined in Flyway migration `backend-java/src/main/resources/db/migration/V1__init_schema.sql` for MySQL 8.0:

1. `users` (UUID PK `CHAR(36)`, unique `email`, `phone_number`, `hashed_password`, `preferred_language`, flags, timestamps)
2. `auth_sessions` (UUID PK, `session_id`, FK `user_id` -> `users`, unique SHA-256 `token_hash`, `expires_at`, `consumed_at`, self-FK `replaced_by_id`, `revoked_at`, `revocation_reason`)
3. `business_categories` (UUID PK, unique `slug`, unique `name`, `description`, `is_active`)
4. `business_ideas` (UUID PK, FK `category_id`, `JSON` lists for skills/equipment/materials, `DECIMAL(14,2)` financial ranges, 8 `CHECK` constraints)
5. `saved_businesses` (composite PK `user_id`, `business_id`)
6. `financial_records` (UUID PK, nullable FKs `user_id`, `business_idea_id`, `record_type`, `JSON` `inputs` & `results`)
7. `government_schemes` (UUID PK, unique `slug`, verification metadata, `JSON` arrays & `eligibility_rules`)
8. `market_evidence` (UUID PK, geography hierarchy, `evidence_type`, `DECIMAL(16,2)` `value`, source attribution)
9. `business_plans` (UUID PK, FK `user_id`, nullable FK `business_idea_id`, `language`, `JSON` `plan_data`)
10. `support_tickets` (`AUTO_INCREMENT` `sequence_number` PK, unique UUID `id`, unique `reference_number`, FK `user_id`, `priority`, `status`, `category`)
11. `support_ticket_activities` (`AUTO_INCREMENT` `activity_number` PK, FK `ticket_sequence_number`, nullable FK `actor_user_id`, `actor_type`, `event_type`, transition columns)

---

## 6. Target Java Spring Boot Architecture (8 Logical Modules)

| Logical Module | Target Package (`com.udyamsetu.*`) | Status in Initial Setup |
| --- | --- | --- |
| **1. Hyper-Local Business Feasibility Analysis** | `service.feasibility` + `controller.BusinessController` | Scoring, catalog, and market evidence services scaffolded; controller pending Stage 2 |
| **2. Financial Engine** | `service.finance` + `controller.CalculatorController`, `FinancialHistoryController` | Entities & repositories ready; services & controllers pending Stage 2 |
| **3. Scheme Manager** | `service.scheme` + `controller.SchemeController` | Entity & repository ready; services & controller pending Stage 2 |
| **4. NLP Integration** | `service.nlp` + `controller.AssistantController`, `BusinessPlanController` | Pending Stage 2 |
| **5. Data Access Layer** | `entity.*`, `repository.*`, Flyway `V1__init_schema.sql` | **Completed** (all 11 entities & 10 Spring Data JPA repositories) |
| **6. AI / NLP Integration** | `ai.*` (`GeminiClient`, `TextGenerationProvider`, metrics) | Pending Stage 2 |
| **7. External Data Source Integration** | `seed.*` (`business_catalog.json`, `government_schemes.json`, `market_evidence`) | Seed JSON copied to `resources/data/`; loader pending Stage 2 |
| **8. Output & Advisory Layer** | `service.support`, `service.dashboard`, `controller.SupportController`, `DashboardController` | Entities & repositories ready; services & controllers pending Stage 2 |
| **Core Platform, Auth & Security** | `config`, `security`, `web.exception`, `service.auth`, `AuthController`, `UserController`, `HealthController` | **Completed** |

### Existing Feature-to-Module Mapping

| Existing frontend feature | FastAPI module | Target Java module |
| --- | --- | --- |
| Sign-in, registration, profile, password change, refresh/logout | `routes/auth.py`, `routes/users.py`, `services/auth_service.py`, `services/auth_sessions.py` | Core auth/security plus `service.auth` |
| Business discovery, saved ideas, feasibility, recommendations | `routes/businesses.py`, `services/business_catalog.py`, `services/business_scoring.py`, `services/market_evidence.py` | Hyper-Local Business Feasibility Analysis |
| Investment, profit, EMI, break-even and saved history | `routes/calculators.py`, `routes/financial_history.py`, `services/financial_calculators.py`, `services/financial_records.py` | Financial Engine |
| Scheme catalog and eligibility/relevance recommendations | `routes/schemes.py`, `services/government_schemes.py`, `services/scheme_eligibility.py` | Scheme Manager |
| Multilingual assistant and AI-generated plans | `routes/assistant.py`, `routes/business_plans.py`, `services/assistant.py`, `services/business_plans.py`, `services/ai/*` | NLP Integration + AI/NLP Integration |
| Manual plans and plan CRUD | `routes/business_plans.py`, `services/business_plans.py` | NLP Integration + Output/Advisory |
| Support ticket creation, search, details and admin updates | `routes/support.py`, `services/support.py` | Output and Advisory Layer |
| Account dashboard | `routes/dashboard.py` | Output and Advisory Layer |
| Udyam Times and static intelligence/editorial UI | Vanilla JS + `frontend/assets/*.json` | Frontend remains unchanged; no backend migration unless a future API integration is explicitly approved |

---

## 7. Migration Risks & Mitigations

1. **JSON Naming (`snake_case` vs `camelCase`)**: Global `SNAKE_CASE` strategy plus explicit `@JsonProperty` on `is_*` booleans (`is_active`, `is_verified`, `is_greenfield`).
2. **MySQL vs PostgreSQL Dialect**: `UUID` stored as `CHAR(36)`, `JSON` mapped via Hibernate 6 `@JdbcTypeCode(SqlTypes.JSON)`, `UTC` enforced via `hibernate.jdbc.time_zone=UTC` and MySQL `serverTimezone=UTC`.
3. **Validation & Error Envelopes**: Global `@RestControllerAdvice` returns HTTP `422` with `VALIDATION_ERROR` and `{type, loc, msg}` details matching FastAPI/Pydantic.
4. **Numeric Rounding Parity**: Financial calculations will use `BigDecimal` with `MathContext(32)`, `RoundingMode.HALF_UP`, and `RoundingMode.CEILING` matching Python `Decimal`.
5. **Cookie & Token Session Parity**: HS256 JWT (`expires_in=600`), Argon2id hashing, `udyam_refresh` / `udyam_csrf` cookie flags, and `PESSIMISTIC_WRITE` row locking with 5-second concurrent refresh grace (`409`).

## 8. Existing Application Workflows

1. **Public discovery**: the browser loads static UI assets, fetches categories/businesses/schemes/market evidence, and applies local filtering and rendering.
2. **Registration/login**: registration validates and persists a user; login validates Argon2id credentials, issues a 10-minute HS256 access token, and creates a rotating opaque refresh session with readable CSRF protection.
3. **Authenticated continuity**: the frontend keeps the access token in memory, sends bearer credentials, refreshes through the cookie/CSRF flow on 401, and logs out by revoking the session.
4. **Feasibility/recommendation**: catalog and user inputs feed deterministic fixed-weight scoring. No model is used for the feasibility score.
5. **Financial planning**: calculators return deterministic decimal results; authenticated users may opt in to save results to `financial_records`.
6. **Scheme advisory**: scheme records are filtered by business and beneficiary context, then assessed with complete/partial/unknown rules and explicit advisory warnings.
7. **AI assistant**: authenticated chat combines request context and optional deterministic calculation context, then invokes Gemini; missing/provider failure conditions return explicit service states.
8. **Business-plan lifecycle**: the backend optionally combines catalog estimates, calculator inputs, and Gemini narrative, while manual plan CRUD remains deterministic and owner-scoped.
9. **Support**: users create and read only their own tickets. An email allowlist provides an independent admin control for listing and updating tickets.
10. **Dashboard**: account-scoped counts, recent plans/calculations, and merged activity feed are derived from persisted user-owned records.

## 9. Initial Setup Verification and Remaining Work

### Completed in this stage

- Inspected frontend API integration and backend route/service/model structure.
- Documented architecture, endpoints, schema, integrations, workflows, features, and migration risks.
- Preserved `frontend/` and `backend/` without edits.
- Prepared `backend-java/` as a separate Spring Boot 3.4/Maven module with Java 21.
- Configured MySQL runtime connectivity, H2 test connectivity, Flyway, JPA/Hibernate, Spring Security, validation, Actuator, and OpenAPI/Swagger dependencies.
- Established 11 JPA entities, 10 Spring Data repositories, auth/health/profile controllers, auth/security services, common DTO/error handling, and the initial Flyway MySQL schema.
- Verified the Java context and health endpoints with Maven: 1 test, 0 failures, build success.

### Migrated in the implementation pass

- Added Java REST controllers for catalog discovery, saved businesses, feasibility, recommendations, market evidence, calculators, financial history, schemes, support, dashboard, business plans, and Gemini assistant chat.
- Added Java implementations of the deterministic financial calculations and fixed-weight feasibility/recommendation scoring.
- Added scheme relevance and source-backed three-state eligibility evaluation.
- Added idempotent startup loading for the maintained 13-category, 22-idea catalog and 5-scheme source JSON.
- Added Gemini REST integration using the existing model, timeout, key, and output-token configuration.
- Added endpoint and calculator tests.

## 10. Integration and Localhost Verification

### Verified locally

- Frontend: `http://127.0.0.1:3001/frontend.html.html` returns HTTP 200.
- Java API health: `/api/v1/health` returns HTTP 200.
- Java database health: `/api/v1/health/db` returns HTTP 200 with the isolated H2 runtime database.
- Seed data: 13 categories, 22 business ideas, and 5 scheme records load successfully.
- Public catalog, business search, scheme list, scheme recommendation, investment/profit/EMI/break-even calculator, and feasibility endpoints return their API envelopes.
- Registration, login, bearer profile access, saved calculations, financial history, saved ideas, business-plan CRUD, dashboard, and support-ticket creation pass live smoke tests.
- Unauthorized profile access returns HTTP 401.
- Maven tests: 4 tests, 0 failures, 0 errors.

### Local database status

- The production configuration remains MySQL/JPA/Flyway.
- The running localhost demonstration uses isolated in-memory H2 because no approved live MySQL/PostgreSQL credentials or migration dump were provided.
- Restarting the H2 process recreates the local database; it is not persistent data storage.
- Live PostgreSQL-to-MySQL record migration and MySQL production CRUD verification remain pending.

### Remaining Python dependencies

- Keep `backend/` operational until production parity and external-data/Gemini checks are complete.
- The existing FastAPI implementation remains the behavioral reference and fallback while the Java implementation is verified.
- No Python components were deleted or removed.

### Microservices and UI

- No Spring Cloud microservices were added; the modular monolith is the verified target architecture.
- The actual repository frontend is standalone HTML, CSS, and vanilla JavaScript, not React source. Its UI and API client were preserved unchanged.

### Not migrated yet

- Calculator, financial-history, catalog, feasibility, market-evidence, scheme, assistant, business-plan, support, dashboard, and Gemini REST-client endpoint implementations are not complete in Java.
- Seed startup and seed data loaders require Stage 2 implementation and a reviewed database target.
- Live PostgreSQL to MySQL data migration, data reconciliation, and production cutover have not been performed.
- MySQL record counts and live user/configuration data remain unavailable because no database credentials or runtime dump were present in the workspace.

### Decisions requiring clarification before Stage 2 migration

1. Confirm the target MySQL database name and an isolated migration/cutover database separate from the existing PostgreSQL database.
2. Confirm whether live existing PostgreSQL data must be migrated to MySQL and provide an approved backup/export or DBA-assisted migration.
3. Confirm production domain/origins and allowed hosts for CORS/cookie/HSTS behavior.
4. Confirm whether Gemini API credentials and model behavior may be preserved exactly, or whether a new provider policy is required.
5. Confirm whether Udyam Times static data remains frontend-only or should be exposed through Java APIs.
6. Confirm the final JWT/cookie compatibility window and whether existing refresh-session families can be migrated.
