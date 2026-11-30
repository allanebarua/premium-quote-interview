---
description: Write and run curl checks against the running API
---

The API must be running on :8080. If it isn't, say so and stop.

Write `scripts/smoke.sh` (bash, `set -euo pipefail`) from `docs/contract.md`. For each endpoint, check the success status, one validation failure (400 with `errors`), one unknown id (404) and each business rule (409). Print `PASS`/`FAIL` per check and exit non-zero on any failure.

Run it and show the results as a table. For each failure, say whether the API or the check is wrong.
