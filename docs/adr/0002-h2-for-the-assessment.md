# 2. In-memory H2 for the assessment

**Status:** accepted for this exercise

## Context

The system is built and reviewed in a short session. Reviewers should be able to run it with only Java and Node installed.

## Decision

Use in-memory H2, with the schema generated from JPA entities and demo data seeded at startup through the services, so seeded records follow the same business rules as API-created ones.

## Consequences

- Zero setup, and every start is a clean state.
- Data is lost on restart. Not suitable beyond a demo.
- The path to production is Postgres with Flyway migrations and `ddl-auto=validate`. Entities and repositories don't change, because JPA isolates them from the database.
