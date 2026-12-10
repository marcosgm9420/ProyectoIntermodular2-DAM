# VulnFollowUp

VulnFollowUp is a vulnerability follow-up platform for small IT teams. It keeps an inventory of assets and ICT providers, tracks vulnerabilities through their life cycle (OPEN → PENDING_REMEDIATION → RESOLVED → CLOSED), stores CVSS 3.1 / 4.0 assessments and imports vulnerability batches from JSON files.

Intermodular project — 2nd year DAM (Desarrollo de Aplicaciones Multiplataforma). Team: Guillermo Gutiérrez, Marcos, Pablo.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation), Maven wrapper |
| Database | PostgreSQL 16 (JPA + JDBC DAO over `NamedParameterJdbcTemplate`) |
| Security | HTTPS with a self-signed PKCS12 certificate (keytool), JWT (HS256), BCrypt, role-based access |
| Web client | React 19 + TypeScript + Vite |
| Mobile client | Android (Kotlin), minSdk 26 |
| API testing | Postman collection + environment |

## Repository layout

```
backend/            Spring Boot REST API
  src/main/java/org/vulnfollowup/
    controller/     REST endpoints
    service/        business logic, JSON import, ExecutorService tasks
    repository/     Spring Data JPA repositories
    dao/            JDBC DAO (filters, sorting, dashboard counts)
    entity/  dto/   JPA entities and request/response records
    security/       JWT service and authentication filter
    config/         security, executor, startup checks
  scripts/          generate-cert.ps1 / generate-cert.sh
  tests/            Postman collection and environment
  .env.example      configuration template (no secrets)
database/
  schema.sql        tables, constraints, view and indexes
  data.sql          roles, sample users, assets and providers
  tests/            integrity checks (constraints must reject bad data)
data/
  vulnerabilities.json          22 valid records for the import
  vulnerabilities_errors.json   20 records with 7 deliberate errors (rollback demo)
web/                React + TypeScript client (login + dashboard)
android/            Android client (login)
docs/
  diagramas/        ER diagram and use-case flow diagrams
  ui/               mobile wireframes exported from the prototype
  evidencias/       screenshots used in the report
```

## 1. Database setup

1. Install PostgreSQL 16 and open pgAdmin (or `psql`).
2. Create an empty database called `vulnfollowup`.
3. Run the scripts in this order:

```bash
psql -U postgres -d vulnfollowup -f database/schema.sql
psql -U postgres -d vulnfollowup -f database/data.sql
```

4. Optional: `database/tests/integrity_check.sql` tries to insert invalid rows; every test must fail with the expected constraint.

Hibernate runs with `ddl-auto: validate`, so the application only starts if the tables match the entities.

## 2. Configuration

Copy the template and fill in your local values. The real `.env` file is ignored by Git.

```bash
cd backend
cp .env.example .env
```

| Variable | Meaning |
|---|---|
| `SERVER_PORT` | HTTPS port (default 8443) |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL connection |
| `SSL_KEYSTORE_PATH`, `SSL_KEYSTORE_PASSWORD` | PKCS12 certificate generated in step 3 |
| `JWT_SECRET` | key used to sign tokens (at least 32 characters) |
| `IMPORT_DATA_DIR` | folder the import endpoint is allowed to read (`../data`) |
| `IMPORT_THREADS` | size of the import thread pool |

## 3. SSL certificate

The certificate is generated locally and is never committed. Use the same password you wrote in `SSL_KEYSTORE_PASSWORD`.

```powershell
# Windows (from backend/)
.\scripts\generate-cert.ps1 -Password "your_password"
```

```bash
# Linux / macOS (from backend/)
sh scripts/generate-cert.sh your_password
```

It creates `certs/vulnfollowup.p12` (server) and `certs/vulnfollowup.crt` (public certificate for the Android client). The certificate covers `localhost`, `127.0.0.1` and `10.0.2.2` (the host seen from the Android emulator). The browser will warn because it is self-signed; accept it once.

## 4. Run the backend

```bash
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Check it with `https://localhost:8443/api/health`. On startup the log shows how many roles, users, assets and vulnerabilities are in the database.

## 5. Run the web client

```bash
cd web
npm install
npm run dev
```

Open `http://localhost:5173`. Vite forwards `/api` requests to `https://localhost:8443` (set `VITE_API_URL` to use another address).

## 6. API overview

| Method | Endpoint | Roles |
|---|---|---|
| POST | `/api/auth/login` | public |
| GET | `/api/health` | public |
| GET | `/api/dashboard` | ADMIN, ANALYST, VIEWER |
| GET / POST | `/api/assets`, `/api/assets/{id}` | read: all · create: ADMIN, ANALYST |
| GET / POST | `/api/vulnerabilities`, `/api/vulnerabilities/{id}` | read: all · create: ADMIN, ANALYST |
| PATCH | `/api/vulnerabilities/{id}/status` | ADMIN, ANALYST |
| POST | `/api/vulnerabilities/{id}/assessment` | ADMIN, ANALYST |
| GET / POST | `/api/providers`, `/api/providers/{id}`, `/api/providers/{id}/report` | read: all · create: ADMIN only |
| POST / GET | `/api/import`, `/api/import/{id}` | ADMIN, ANALYST |

`GET /api/vulnerabilities` accepts `status`, `severity`, `assetId`, `assigneeId`, `minScore`, `maxScore` and `sort` (`score`, `date`, `target`, `code`).

Every error uses the same JSON format: `{ "code": "...", "message": "...", "details": [...] }` (400, 401, 403, 404, 409).

## 7. Sample users

All demo users share the password `Demo1234!` (stored as a BCrypt hash in `data.sql`).

| Username | Role | Can do |
|---|---|---|
| `admin` | ADMIN | everything, including ICT providers |
| `analyst1`, `analyst2` | ANALYST | assets, vulnerabilities, CVSS, status changes, imports |
| `viewer` | VIEWER | read only |

## 8. Postman

1. Import `backend/tests/VulnFollowUp.postman_collection.json` and `backend/tests/VulnFollowUp.postman_environment.json`.
2. Select the **VulnFollowUp** environment.
3. In Postman settings disable *SSL certificate verification* (self-signed certificate).
4. Run the folders in order: the login requests save the token in the environment and the next requests use it.

The collection covers HTTPS, login for each role, 401/403 rejections, assets, vulnerabilities (filters, CVSS, status changes, 404/409) and the JSON import (successful run and run with errors).

## 9. JSON import

`POST /api/import` with `{ "fileName": "vulnerabilities.json" }` returns `202 Accepted` and a task id. The import runs in an `ExecutorService` thread and is transactional: every record is validated first and, if any record is wrong, nothing is saved and the job ends as `FAILED` with an error report (record number, field and reason). Check the result with `GET /api/import/{id}`.

## UI/UX Design & Prototypes

- Figma prototype: _link pending (added by the team)_
- Exported wireframes: [`docs/ui`](docs/ui) — login, dashboard, vulnerability list, vulnerability detail and status change.

![Mobile screens](docs/ui/00_flujo_pantallas.png)

## Diagrams

- ER model: [`docs/diagramas/er_vulnfollowup.png`](docs/diagramas/er_vulnfollowup.png) (editable source: `VulnFollowUp_ER.drawio`)
- Use-case flows: `docs/diagramas/cu01_flujo.png` … `cu04_flujo.png` (login, assets, vulnerability life cycle, JSON import)
