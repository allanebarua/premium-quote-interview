# Project

Full-stack app: Spring Boot API in `api/`, Vue 3 PWA in `web/`. Built under a time box, so a working thin slice beats breadth: get one feature working end to end (entity → endpoint → test → screen) before widening.

Folder-specific conventions live in `api/CLAUDE.md` and `web/CLAUDE.md`.

## Commands

- `make dev`: API on :8080 and web on :5173 (Vite proxies `/api` and `/actuator` to the API)
- `make test`: backend `verify` (tests + format check) and frontend tests
- `make check`: everything CI runs
- `make format`: Spotless (Java) and Prettier (web)
- `make gen-api`: regenerate `web/src/api/schema.d.ts` from the running API's OpenAPI spec

Swagger UI: http://localhost:8080/docs. H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:app`, user `sa`).

## Shared API contract

Both sides depend on this. Change them together.

- Endpoints live under `/api/<plural-noun>`; JSON uses camelCase; enums travel as their UPPER_CASE names.
- Create returns `201` with a `Location` header and the created resource.
- Errors are RFC 9457 `application/problem+json`: `{ title, status, detail, requestId, errors? }`, where `errors` maps field name to message on validation failures.
  - Backend: `api/.../common/ApiExceptionHandler.java`. Throw `NotFoundException` (404) or `ConflictException` (409) subclasses; never build error JSON by hand.
  - Frontend: `web/src/api/http.ts` turns these into `ApiError` (`fieldErrors`, `requestId`).
- Every response carries `X-Request-Id`; errors include it so users can quote it.
- After changing endpoints, run `make gen-api` and use the generated types in the web app.

## Working rules

- Run `make test` before saying a task is done, and report failures honestly.
- Prefer the existing helpers in `common/`, `web/src/api`, `web/src/components` and `web/src/composables` over new ones.
- No secrets in the repo; configuration comes from environment variables.
- Comments are rare and explain *why*, never *what*. Explanations go in docstrings.
- Add a short entry to `AI.md` when AI output needed a correction worth recording.

## Feature workflow

`/plan` → `/backend` (background) + `/design` → `/frontend` → `/join` → `/smoke` → `/review` → `/ship`, with `/save` after each step. `docs/contract.md` is the source of truth for both halves.
