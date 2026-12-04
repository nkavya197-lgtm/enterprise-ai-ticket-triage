# UAT Cases

| Case | Input | Expected | Actual | Status |
|---|---|---|---|---|
| UAT-01 | Login failure after OTP | Category Authentication, Priority High | Authentication / HIGH | Pass |
| UAT-02 | Invoice total mismatch | Category Billing, Priority Medium | Billing / MEDIUM | Pass |
| UAT-03 | API timeout at checkout | Category Payments/API, Priority High | Payments / HIGH | Pass |
| UAT-04 | Slow monthly report | Category Database/Performance, Priority Medium | Performance / MEDIUM | Pass |
| UAT-05 | Dashboard access pending | Category Access, Priority Medium | Access / MEDIUM | Pass |
| UAT-06 | Payment status pending | Category Payments, Priority High | Payments / HIGH | Pass |

## Go-live checklist
- [ ] Ticket creation validates required fields
- [ ] Triage result is saved with source = RULE or GEMINI
- [ ] Audit event is created for create, triage, and status change
- [ ] Fallback works when Gemini key is missing
- [ ] Demo uses sample tickets only
