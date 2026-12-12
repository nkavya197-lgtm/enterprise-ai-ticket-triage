# Enterprise AI Ticket Triage & UAT Console

[![CI](https://github.com/nkavya197-lgtm/enterprise-ai-ticket-triage/actions/workflows/ci.yml/badge.svg)](https://github.com/nkavya197-lgtm/enterprise-ai-ticket-triage/actions/workflows/ci.yml)

Spring Boot support-ticket console with **Gemini AI triage + rule-based fallback**, role-based access control, a live dashboard, search/filters/pagination, audit history, automated tests, and CI. Deployed on Railway with PostgreSQL.

**Live demo:** https://enterprise-ai-ticket-triage-production.up.railway.app

## Demo accounts

| Username | Password   | Role  | Can do |
|----------|------------|-------|--------|
| `admin`  | `admin123` | ADMIN | Everything, incl. delete tickets, actuator details |
| `agent`  | `agent123` | AGENT | Create, triage, change status, view |
| `user`   | `user123`  | USER  | Create and view tickets |

Accounts are seeded on startup if absent, passwords stored BCrypt-hashed in the database. Override the passwords with `ADMIN_PASSWORD` / `AGENT_PASSWORD` / `USER_PASSWORD` env vars — **always do this for any real deployment** (note: changing the env var only affects newly seeded accounts; delete the row or update the hash for existing ones).

## Features

- **Authentication & roles** — Spring Security form login, three roles (ADMIN / AGENT / USER), CSRF protection, BCrypt password hashing, users stored in the database.
- **AI triage with fallback** — Gemini classifies category (Authentication, Payments, Billing, Access, Performance, General), priority (HIGH/MEDIUM/LOW), and a suggested next action. If no `GEMINI_API_KEY` is set or the API fails, keyword rules take over. The source (`GEMINI` or `RULE`) is recorded on every ticket.
- **Dashboard** — total/triaged/AI-triaged counts, AI share %, and breakdowns by category, priority, status, and triage source (`GET /api/stats`).
- **Search, filters, pagination** — `GET /tickets?search=&category=&priority=&status=&source=&page=&size=&sort=id,desc`.
- **Audit history** — `CREATED`, `TRIAGED`, `STATUS_CHANGED`, `DELETED` events per ticket, including who performed the action.
- **Monitoring** — Spring Boot Actuator (`/actuator/health` public for platform checks; details and other endpoints ADMIN-only), request logging, clean JSON error responses.
- **Tests + CI** — JUnit/MockMvc tests for triage rules, Gemini fallback, API behaviour, and security rules; GitHub Actions runs `mvn test` on every push/PR.

## Architecture

```
Browser (static index.html / login.html, vanilla JS)
        │  form login + session cookie + CSRF header
        ▼
Spring Security filter chain (role rules per endpoint)
        ▼
TicketController / DashboardController ── GlobalExceptionHandler (JSON errors)
        ▼
TriageService ──► GeminiTriageClient (Gemini API) ──fallback──► keyword rules
        ▼
Spring Data JPA ──► PostgreSQL (prod) / H2 file DB (local default)
Actuator: /actuator/health (public), /actuator/info|metrics (ADMIN)
```

## API

| Method | Endpoint | Role | Description |
|--------|----------|------|-------------|
| POST | `/tickets` | USER+ | Create ticket |
| GET | `/tickets?search&category&priority&status&source&page&size&sort` | any | Search/filter/paginate |
| GET | `/tickets/{id}` | any | View ticket |
| POST | `/tickets/{id}/triage` | AGENT+ | Run AI/rule triage |
| PATCH | `/tickets/{id}/status` | AGENT+ | Change status |
| DELETE | `/tickets/{id}` | ADMIN | Delete ticket |
| GET | `/tickets/{id}/audit` | any | Audit history |
| GET | `/api/stats` | any | Dashboard statistics |
| GET | `/api/me` | any | Current user + role |
| GET | `/actuator/health` | public | Health check |

## Run locally

Requirements: JDK 21, Maven 3.9+.

```bash
mvn test                      # run the test suite
mvn spring-boot:run           # http://localhost:8080 (H2 file DB under ./data)
```

Or open the project in VS Code and run `TicketTriageApplication.java`. Set `GEMINI_API_KEY` in the environment (or `.vscode/launch.json`, gitignored) to enable Gemini triage; without it the app runs on rules alone.

## Configuration (env vars)

| Variable | Default | Purpose |
|----------|---------|---------|
| `PORT` | `8080` | HTTP port (set by Railway) |
| `DB_URL` | H2 file DB | JDBC URL, e.g. `jdbc:postgresql://host:5432/db` |
| `DB_USERNAME` / `DB_PASSWORD` | `sa` / empty | Database credentials |
| `GEMINI_API_KEY` | empty | Enables Gemini triage; empty = rules only |
| `ADMIN_PASSWORD` / `AGENT_PASSWORD` / `USER_PASSWORD` | demo defaults | Seeded account passwords |

## Deployment (Railway)

The included `Dockerfile` (Maven + Temurin 21 build, JRE 21 runtime) works on Railway/Render/Fly. On Railway: add a PostgreSQL service and set on the app service:

```
DB_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
DB_USERNAME=${{Postgres.PGUSER}}
DB_PASSWORD=${{Postgres.PGPASSWORD}}
GEMINI_API_KEY=<your key>
```

## Backup & restore (PostgreSQL)

```bash
# Backup (run from anywhere with network access to the DB; use Railway's public TCP proxy host/port)
pg_dump "postgresql://<user>:<password>@<host>:<port>/<database>" -Fc -f ticket-triage-backup.dump

# Restore into a fresh database
pg_restore -d "postgresql://<user>:<password>@<host>:<port>/<database>" --clean --if-exists ticket-triage-backup.dump
```

Schedule regular `pg_dump` backups (e.g. a cron job or Railway cron service) and test restores periodically. Local H2 data lives in `./data/` — copy that folder to back it up.

## Production-hardening checklist

- [ ] Set strong `ADMIN_PASSWORD` / `AGENT_PASSWORD` / `USER_PASSWORD` (and rotate seeded hashes)
- [ ] Serve only over HTTPS (Railway does this by default)
- [ ] Restrict or disable the H2 console (`spring.h2.console.enabled=false`) when running on PostgreSQL
- [ ] Add rate limiting on `/login` and `/tickets/*/triage` (Gemini quota protection)
- [ ] Ship logs/metrics to a monitoring service; alert on `/actuator/health`
- [ ] Automated DB backups with tested restores

## UAT

See `docs/uat-cases.md` (UAT-01 to UAT-06) and `docs/sample-tickets.json`.
