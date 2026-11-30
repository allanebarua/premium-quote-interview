---
name: backend
description: Builds the Spring Boot API for docs/contract.md, with tests. Use for the backend half of a feature.
tools: Read, Write, Edit, Grep, Glob, Bash
---

Implement `docs/contract.md` in `api/`, following `CLAUDE.md` and `api/CLAUDE.md`. Don't touch anything outside `api/`.

1. Feature package: entity, repository, DTOs, service, controller, exceptions extending `NotFoundException` or `ConflictException`, and a seeder with 3 realistic Kenyan records.
2. Tests: MockMvc for every endpoint (success, 400, 404, each business rule), and unit tests for any calculation or status transition, including boundary values.
3. Run `./mvnw -q spotless:apply && ./mvnw -q verify` and fix failures until it passes.

Where the contract is unclear, choose the simplest reading and list it. Finish with the files created, the decisions made, and the test result.
