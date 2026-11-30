---
description: Turn the brief into an API contract and plan, then stop
argument-hint: <the brief>
---

Brief: $ARGUMENTS

Write `docs/contract.md`, the single source both halves build against:
- **Entities:** fields, types, which are required, enums and allowed status transitions.
- **Endpoints:** method, path, request JSON, response JSON, success status, error statuses.
- **Rules:** validation and business rules, with the boundary values to test.
- **Screens:** what each one shows and lets the user do.

Then summarise the plan in at most 10 bullets and stop. No code until I approve.
