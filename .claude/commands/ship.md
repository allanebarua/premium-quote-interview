---
description: Finish the docs, run all checks, commit and push
---

1. `README.md`: system name and summary, "What's built", the API table (from `docs/contract.md`), and design decisions.
2. `AI.md`: one log row per step: what AI produced, and what I changed and why.
3. Run `make check` and fix failures.
4. Commit and push, then show me the commit and the CI status (`gh run list -L 1`).
