# API conventions (Spring Boot 4, Java 25)

## Structure

Package by feature: everything for a feature lives in `ke.apa.api.<feature>`:

```
<feature>/
  <Entity>.java            @Entity
  <Entity>Repository.java  extends JpaRepository<Entity, Long>
  <Entity>Service.java     @Service, owns transactions, returns DTOs
  <Entity>Controller.java  @RestController, thin: validate, delegate, shape the response
  <Entity>Dtos.java        request/response records
  <Entity>NotFoundException.java extends common.NotFoundException
  <Entity>Seeder.java      CommandLineRunner with 3 realistic records, created through the service
```

Shared infrastructure is in `common/`: error handling, request ids, CORS. Don't duplicate it per feature.

## Rules

- Constructor injection with `final` fields. No field `@Autowired`.
- DTOs are records. Requests carry Bean Validation annotations (`@NotBlank`, `@NotNull`, `@Positive`, `@PastOrPresent`, ...); controllers take `@Valid @RequestBody`. Never expose entities from controllers.
- Entities: `protected` no-arg constructor, a full constructor, getters, and no setters. State changes go through intention-revealing methods (`claim.moveTo(status)`) that enforce the rules. No Lombok `@Data`; no `equals`/`hashCode` on entities.
- `@Enumerated(EnumType.STRING)` always. Money is `BigDecimal` with `@Column(precision = 14, scale = 2)`; compare with `compareTo`, round with an explicit `RoundingMode`.
- Status workflows: put allowed transitions on the enum (`canMoveTo`) and throw a `ConflictException` subclass for invalid ones.
- Retry safety: when clients may resend a create, give it a unique business reference (`@Column(unique = true)`) and return 409 on duplicates.
- `@Transactional` on service methods (`readOnly = true` for reads). Convert entities to DTOs inside the service.
- Relationships: `@ManyToOne(fetch = FetchType.LAZY)`; use `JOIN FETCH` or `@EntityGraph` for lists to avoid N+1.
- Error messages sent to clients are text we wrote; never `ex.getMessage()` from framework or database exceptions.
- `String.toUpperCase(Locale.ROOT)`, not the default locale.

## Tests

- `@SpringBootTest @AutoConfigureMockMvc` (import `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`) for each endpoint: happy path, validation 400 with `$.errors.<field>`, 404, and every business rule, including boundaries.
- Plain unit tests (no Spring) for calculators and state machines.
- JSON bodies in tests use text blocks (`"""`).

## Commands

- `./mvnw -q spotless:apply` formats; `./mvnw verify` fails on unformatted code.
- `./mvnw verify` runs tests and the format check.
- `./mvnw spring-boot:run` starts on :8080.
