# Udyam Setu

Udyam Setu is an independent rural business advisory and financial planning platform. It is **not an official government service** and is not affiliated with the Government of India or any government department.

## Features

- Account registration, login, profiles and server-managed refresh sessions.
- Account-scoped dashboard, saved business ideas, business plans and financial history.
- Business opportunities, recommendations and financial calculators.
- Government scheme information with verification labels and official-source links.
- Optional authenticated Gemini assistant; it is unavailable when the provider is not configured or responding.
- Support tickets and administrator controls.
- Udyam Times: source-attributed rural business and agriculture news, multilingual editions, archives, budgets and agricultural intelligence.
- English, Hindi, Urdu and Marathi interface support, including Urdu right-to-left layout.

Financial estimates are planning aids, not guaranteed income. Scheme recommendations do not confirm eligibility, funding or approval. News, mandi observations and forecasts must be read with their source, date and verification status.

## Technology stack

- Frontend: standalone HTML, CSS and JavaScript; Tailwind CSS is built locally for production.
- Backend: Python 3.12, FastAPI, Pydantic Settings, SQLAlchemy 2.x, Psycopg 3 and Alembic.
- Database: PostgreSQL.
- Tests: Pytest, Node's test runner and CSS build checks.
- Production container: Dockerfile with a single Uvicorn worker behind a trusted HTTPS ingress.

## Prerequisites

- Python 3.12
- Node.js 22 and npm
- PostgreSQL 17 or a compatible PostgreSQL release
- Docker for building the production image

## Local setup

### Backend

From the repository root in Windows PowerShell:

```powershell
if (-not (Test-Path backend\.venv)) { py -3.12 -m venv backend\.venv }
backend\.venv\Scripts\Activate.ps1
python -m pip install -r backend\requirements-dev.txt
if (-not (Test-Path backend\.env)) { Copy-Item backend\.env.example backend\.env }
```

Set `DATABASE_URL` and a strong, unique `SECRET_KEY` in the local, ignored `backend\.env`. Configure a **dedicated development database** before applying migrations. The example URL points at a local database name; it is not permission to migrate the existing `udyam_setu` database. Verify the target with `SELECT current_database()` and inspect `alembic current` and `alembic heads` first. Apply migrations only to the intended development database:

```powershell
Set-Location backend
alembic upgrade head
```

Do not apply migration `20261213_07` to the existing/original database without a separately approved release plan and a verified backup. See [backend production deployment notes](backend/PRODUCTION_DEPLOYMENT.md).

Start FastAPI on the local development port:

```powershell
Set-Location backend
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8001
```

### Frontend

In another terminal from the repository root:

```powershell
python .\frontend\serve_frontend.py --port 3001
```

Open `http://127.0.0.1:3001/frontend.html.html`. The centralized API client maps local frontend ports 3001/3002 to the development backend on 8001. In production it uses same-origin `/api/v1`; no production hostname is hardcoded.

### Build local production CSS

```powershell
npm ci
npm run build:css
npm run test:css
```

The generated `frontend/assets/udyam.css` is a runtime asset and is included in the production image.

## Configuration

Use `backend/.env.example` for local development and `backend/.env.production.example` as a sanitized production template. Set production values in the hosting provider's secret manager, never in project files or frontend code.

Required production settings include:

| Variable | Purpose |
| --- | --- |
| `ENVIRONMENT` | Must be `production` |
| `DATABASE_URL` | PostgreSQL URL with verified TLS and provider CA configuration |
| `SECRET_KEY` | Unique, high-entropy server-side signing secret |
| `CORS_ORIGINS` | Exact HTTPS origins; no wildcard with credentialed requests |
| `ALLOWED_HOSTS` | Exact service hostnames |

Optional/server-only settings include `APP_NAME`, `APP_VERSION`, `ACCESS_TOKEN_EXPIRE_MINUTES`, `SUPPORT_ADMIN_EMAILS`, `LOGGING_LEVEL`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `GEMINI_TIMEOUT_SECONDS`, `GEMINI_THINKING_LEVEL`, `AUTH_LOGIN_REQUESTS_PER_MINUTE`, `ASSISTANT_REQUESTS_PER_MINUTE` and `ASSISTANT_MAX_OUTPUT_TOKENS`. Gemini is optional; keep the key on the backend and show an honest unavailable state if generation cannot be performed. `TRUSTED_PROXY_IPS` should contain only the actual ingress proxy addresses when proxy headers are enabled.

## Tests and security checks

From the repository root:

```powershell
Set-Location backend
.\.venv\Scripts\python.exe -m pytest -q
.\.venv\Scripts\python.exe -m compileall -q app
Set-Location ..
npm run test:css
$frontendTests = Get-ChildItem frontend\tests -Filter '*.test.cjs' | ForEach-Object { $_.FullName }
node --test $frontendTests
.\backend\.venv\Scripts\python.exe -m pytest -q frontend\tests
```

The optional PostgreSQL integration test performs read-only `SELECT 1` and `current_database()` checks against the configured `DATABASE_URL` and asserts that the database is named `udyam_setu`:

```powershell
Set-Location backend
$env:UDYAM_RUN_DB_INTEGRATION = "1"
.\.venv\Scripts\python.exe -m pytest -q tests/test_database_integration.py
Remove-Item Env:UDYAM_RUN_DB_INTEGRATION
```

Confirm the selected database before enabling that flag. The general test suite primarily uses isolated SQLite fixtures; those tests are not evidence of live PostgreSQL behavior. Run `python deploy/audit-secrets.py` from the repository root for a redacted source scan. It reports file/rule matches only, not secret values.

## Production deployment

Build with `docker build -t udyam-setu .`. `deploy/start-production.sh` binds Uvicorn to `0.0.0.0`, reads `PORT` (default `10000`) and runs one worker. Put the container behind an HTTPS ingress that owns TLS, redirects, HSTS and gateway abuse limits for login, registration, support and AI routes. Restrict ingress to the app and use verified TLS for PostgreSQL. Do not expose Uvicorn directly.

Production should serve the standalone frontend and `/api/v1` from one HTTPS origin. Preserve CSP, exact-origin CORS, trusted hosts/proxy rules, secure cookies, CSRF validation, rate limits and authentication protections. This repository does not define a production domain or hosting account.

Before a database release, verify and retain a database backup, confirm the target database and Alembic revision, apply only the reviewed migration, and verify health/data integrity. Roll back application code first when needed; recover schemas with a reviewed forward migration. Test restores only in an isolated database. Do not reset or reseed production data.

## Java Spring Boot migration

The migrated Java backend is in `backend-java/`. It uses Java 21, Spring Boot 3.4, Spring Data JPA/Hibernate, MySQL as the production database, H2 only for isolated local/test validation, Flyway, Spring Security, and OpenAPI.

Start the unchanged frontend on port 3001:

```powershell
py -3.12 frontend\serve_frontend.py --port 3001
```

Start the Java backend on port 8001 with an isolated in-memory database:

```powershell
Set-Location backend-java
$maven="C:\Program Files\NetBeans-21\netbeans\java\maven\bin\mvn.cmd"
& $maven spring-boot:run '-Dspring-boot.run.arguments=--server.port=8001 --spring.datasource.url=jdbc:h2:mem:udyam_setu;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;NON_KEYWORDS=VALUE;DB_CLOSE_DELAY=-1 --spring.datasource.username=sa --spring.datasource.password= --spring.datasource.driver-class-name=org.h2.Driver --spring.jpa.hibernate.ddl-auto=validate --spring.flyway.enabled=true --udyam.seed-on-startup=true --udyam.demo-user-seed-on-startup=true --udyam.secret-key=local-development-only-secret-key-at-least-32-bytes --udyam.cookie-secure=false'
```

Open `http://127.0.0.1:3001/frontend.html.html`.

The Java API base is `http://127.0.0.1:8001/api/v1`. Swagger is available at `http://127.0.0.1:8001/docs` in development. MySQL configuration is provided in `backend-java/.env.example` and `application.yml`; do not start against a production MySQL database until credentials and migration approval are available.

## GitHub and Vercel frontend deployment

The root `vercel.json` defines one Vercel multi-service project: `app` builds the existing static HTML/CSS/JavaScript frontend, and `backend` builds the Java Spring Boot API from `backend-java/Dockerfile`. The `/api/v1/*` route goes to Java; other paths go to the frontend. The original Python FastAPI backend remains in `backend/` but is not selected for this deployment. The root `Dockerfile` still belongs to that legacy Python backend and is deliberately not used by the Vercel services.

Import `pawanchoudhary241418-hub/minorjava` as a **Services** project with the repository root (`.`) selected. Vercel should detect the two configured services, `app` and `backend`; do not import `backend/` as a FastAPI project or select the root Container preset. The frontend build runs `npm run build:vercel` and publishes `dist`; the Java service uses the Vercel Container Runtime (currently beta) and listens on Vercel's `PORT`.

Before deploying, add the Java service's environment variables in the Vercel project settings. Required production values include `ENVIRONMENT=production`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, a unique 32+-byte `SECRET_KEY`, `CORS_ORIGINS` set to the exact HTTPS frontend origin, and `ALLOWED_HOSTS` containing that origin's hostname. Keep `COOKIE_SECURE=true`. Set `UDYAM_SEED_ON_STARTUP=true` to initialize catalog and scheme data in a newly migrated database, and leave `UDYAM_DEMO_USER_SEED_ON_STARTUP=false` in production. The fixed demo account is for local development only. Gemini is optional; set `GEMINI_API_KEY` only if the assistant is enabled.

Use a persistent MySQL provider; Vercel containers do not provide persistent database storage. Preview deployments have distinct Vercel origins, so authentication/origin validation requires explicitly allowlisting each preview origin or testing production on a stable custom domain. A successful build alone does not verify MySQL access, schema migration, cookie/auth behavior, or external integrations; verify the deployment logs and health endpoint after configuring the database and secrets.

## Udyam Times updates

`.github/workflows/udyam-times-update.yml` schedules two runs daily at 07:00 and 19:00 IST (`30 1 * * *` and `30 13 * * *` UTC) and supports manual dispatch. The workflow validates candidate snapshots and uploads them as artifacts; it does **not** automatically publish them to the public site. Review source permissions, freshness, attribution and validation before a human-approved release. Weather refresh remains conditional on the repository owner confirming the applicable non-commercial terms. A configured workflow is not proof that a scheduled run succeeded.

## Further documentation

- [Deployment preparation](DEPLOYMENT_PHASE3_MODULE_7A.md)
- [Earlier deployment notes](DEPLOYMENT_PREPARATION_MODULE_7A.md)
- [Backend setup and API reference](backend/README.md)
- [Backend production, migration and recovery procedures](backend/PRODUCTION_DEPLOYMENT.md)
