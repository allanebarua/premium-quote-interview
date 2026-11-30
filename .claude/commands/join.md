---
description: Connect the frontend to the real API
---

The API must be running on :8080. If it isn't, say so and stop.

1. Run `cd web && npm run gen:api`.
2. In each `src/api/<feature>.ts`, swap the hand-written types for the generated ones and the mock data for `api.*` calls. Delete the `.mock.ts` files.
3. Each type error is a mismatch between the contract and the API: fix it and say which side changed and why.
4. Run `make check`.
