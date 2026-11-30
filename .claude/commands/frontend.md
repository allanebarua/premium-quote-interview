---
description: Build the approved mockup as Vue screens, on mock data
---

Implement `docs/design/screens.html` in `web/`, following `web/CLAUDE.md`.

- `src/api/<feature>.ts`: types copied from `docs/contract.md`, and one function per endpoint that takes an `AbortSignal`. For now each returns data from `src/api/<feature>.mock.ts` after a short delay, so loading states show.
- Views, routes and a nav link, built with `FormField`, `AsyncState` and `useApiQuery`.
- Run `npm run lint && npm run test && npm run build` until they pass.
