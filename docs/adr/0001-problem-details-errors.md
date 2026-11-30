# 1. Problem-detail errors for every failure

**Status:** accepted

## Context

API clients (the PWA, and in a real deployment partner systems) need to handle errors without special-casing each endpoint. Spring's defaults return different shapes for validation errors, parse errors, unknown routes and unexpected failures.

## Decision

Every error is RFC 9457 `application/problem+json`, produced in one place (`ApiExceptionHandler`, extending `ResponseEntityExceptionHandler`):

- validation failures add an `errors` map from field to message
- every problem includes the `requestId` that also appears in the `X-Request-Id` header and the server logs
- client-facing messages are text we wrote; framework and database messages go only to the logs
- features signal outcomes by throwing `NotFoundException` (404) and `ConflictException` (409) subclasses; unique-constraint violations also map to 409

## Consequences

- Clients parse one error format. The PWA maps `errors` straight onto form fields.
- Support can trace a user-reported error through the logs from its reference id.
- New exception types need a mapping, or they fall through to a generic 500, which is safe but less helpful.
