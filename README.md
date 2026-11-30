# <System name>

![CI](../../actions/workflows/ci.yml/badge.svg)

<One paragraph: what the system does and who uses it.>

## What's built

- [ ] <Feature: endpoint(s) and screen(s)>
- [ ] <Feature>

## Architecture

```mermaid
flowchart LR
    U[User / installed PWA] --> W["Vue 3 PWA<br/>web/"]
    W -->|"/api (JSON)"| A["Spring Boot API<br/>api/"]
    A --> D[("H2 in-memory<br/>(Postgres-ready via JPA)")]
    W -.->|"service worker cache<br/>(network-first GETs)"| W
```

| Layer | Stack |
|---|---|
| API | Spring Boot 4, Java 25, Spring Data JPA, Bean Validation, springdoc OpenAPI |
| Web | Vue 3, TypeScript, Vite, Vue Router, Pinia, vite-plugin-pwa |
| Quality | JUnit 5 + MockMvc, Vitest, Spotless, ESLint + Prettier, GitHub Actions |

## Running it

Requirements: Java 25, Node 24.

```bash
make setup   # install web dependencies
make dev     # API on :8080, web on :5173
```

- App: http://localhost:5173
- API docs (Swagger UI): http://localhost:8080/docs
- Tests and checks: `make check`
- Container: `make docker`, then http://localhost:8080/docs

## API

| Method | Path | Description | Success | Errors |
|---|---|---|---|---|
| | | | | |

Errors use RFC 9457 problem details (`application/problem+json`) with per-field `errors` on validation failures, and a `requestId` that matches the `X-Request-Id` response header and the server logs.

## Design decisions

- <Decision: what and why>
- Consistent problem-detail errors for every failure: [ADR 0001](docs/adr/0001-problem-details-errors.md)
- In-memory H2 for this exercise: [ADR 0002](docs/adr/0002-h2-for-the-assessment.md)

## How AI was used

See [AI.md](AI.md): the workflow, what was generated, and what was corrected after review.

## Next steps

- Authentication and role-based access (Spring Security, OAuth2 resource server)
- Postgres with Flyway migrations
- Pagination and filtering on list endpoints
- End-to-end tests (Playwright)
- Deployment: container image to a registry, then Kubernetes or a managed container platform
