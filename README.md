# Enterprise AI Ticket Triage & UAT Console

In-progress POC for Oracle Associate Consultant relevance.

## Problem
Enterprise support teams spend time manually reading tickets, deciding priority, and routing work. This console creates tickets, stores them in SQL, runs AI-assisted triage, falls back to rules when AI is unavailable, and records audit history for UAT/go-live review.

## Day 1 scope
- Create and list tickets through REST APIs
- Store tickets, triage results, and audit events in SQL
- Rule-based triage first; Gemini integration next
- Sample tickets and UAT cases included for demo

## Endpoints
- POST /tickets
- GET /tickets
- GET /tickets/{id}
- POST /tickets/{id}/triage
- PATCH /tickets/{id}/status

## Run notes
Set database values in application.properties. Add GEMINI_API_KEY later; Day 1 works with rule fallback.
