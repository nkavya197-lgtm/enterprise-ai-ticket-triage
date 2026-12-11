# Enterprise AI Ticket Triage & UAT Console

Java Spring Boot POC for enterprise support-ticket triage, UAT checks, status tracking, and audit history.

## Problem
Enterprise support teams spend time manually reading tickets, deciding priority, and routing work. This console creates tickets through REST APIs, classifies category and priority, suggests the next action, tracks status changes, and records audit events for UAT/go-live review.

## Current scope
- Create, list, and view tickets through REST APIs
- Validate required ticket fields before creation
- Gemini AI triage with rule-based fallback; the triage source is recorded as `GEMINI` or `RULE`. Set `GEMINI_API_KEY` to enable Gemini; without it the app still works on rules alone.
- Update ticket status through an API endpoint
- Record audit events for create, triage, and status change
- SQL schema included for tickets, triage results, and audit events
- Sample tickets and UAT cases included for demo

## Endpoints
- `POST /tickets` - create a ticket
- `GET /tickets` - list tickets
- `GET /tickets/{id}` - view one ticket
- `POST /tickets/{id}/triage` - classify category, priority, next action, and source
- `PATCH /tickets/{id}/status` - update ticket status
- `GET /tickets/{id}/audit` - view audit events for a ticket

## Run locally
Open the project in VS Code and run `TicketTriageApplication.java`. The local profile uses an H2 file database under `./data`, so tickets persist across local restarts without a local PostgreSQL install.

## Demo flow
1. Create a login/OTP ticket.
2. Run triage and verify `Authentication / HIGH`.
3. Update status to `IN_PROGRESS`.
4. Open the audit endpoint and verify `CREATED`, `TRIAGED`, and `STATUS_CHANGED` events.

## UAT
See `docs/uat-cases.md`. UAT-01 to UAT-06 are marked Pass with actual outputs recorded.

## Deployment
The app is PostgreSQL-ready through JPA. For a hosted deployment, set:

- `DB_URL=jdbc:postgresql://<host>:<port>/<database>`
- `DB_USERNAME=<database user>`
- `DB_PASSWORD=<database password>`
- `PORT=<platform port>` if the host provides one

Local runs default to an H2 file database under `./data`, so tickets persist across local restarts without a local PostgreSQL install. A `Dockerfile` is included for container-based hosts.
