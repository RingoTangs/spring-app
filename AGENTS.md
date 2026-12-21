# Repository Guidelines

## Project Structure

This repository is a single-module Spring Boot 4.1.1 Web template using Java 21 and Maven. Production code lives in `src/main/java/org/example/`: `Application` is the minimal entry point and `framework/` contains application-wide mechanisms such as `StartupLogger`. Configuration lives in `src/main/resources/`. Tests mirror the application package under `src/test/java/org/example/`. Generated classes, reports, and executable JARs belong in `target/`; do not commit them. There are no frontend assets currently.

## Build, Test, and Development Commands

Use JDK 21 and the included Maven Wrapper (Maven 3.9.15) by default; no Maven installation is required. The wrapper does not install a JDK. Maven 3.9.x is supported; Maven Enforcer checks Java and Maven versions during validate. No operating system, JDK vendor, or JDK patch version is prescribed. On Windows, use `mvnw.cmd` instead of `./mvnw`.

- `./mvnw clean verify`: clean stale artifacts, run tests, package the executable JAR, and check Java formatting.
- `./mvnw test`: run the test suite without packaging.
- `./mvnw spotless:apply`: format production and test Java sources.
- `./mvnw spotless:check`: check Java formatting without changing files.
- `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`: run locally with Swagger enabled.
- `java -jar target/spring-app-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev`: run the packaged application.

The default port is 8080. `ExampleController` is registered only with the `dev` profile; default and prod must not expose `/examples/**`. In dev, `GET /examples/success` returns JSON containing the message `Hello World!`.

## Coding Style & Naming Conventions

Use Spotless with the pinned Google Java Format AOSP style: four-space indentation, opening braces on the declaration line, PascalCase class names, camelCase methods and fields, and lowercase package names. Use two-space YAML indentation. `.editorconfig` requires UTF-8, LF endings, and a final newline. Spotless controls Java layout and import ordering; run `./mvnw spotless:apply` before submitting changes. Formatting checks run during `verify`. No separate lint plugin is configured. Keep startup logic in components rather than expanding `Application.main`. Let the Boot parent manage dependency versions; declare additional library versions in POM properties.

## Testing Guidelines

Use JUnit Jupiter, Spring Boot Test, and MockMvc. Name test classes `*Test` and use descriptive method names. Cover changed HTTP behavior and configuration behavior, particularly Swagger availability in default, `dev`, and `prod` environments. Add tests for new endpoints. Tests that exercise example endpoints must explicitly activate dev; default/prod isolation tests must not import the example controller to bypass its profile. No numeric coverage threshold is configured. Run `./mvnw clean verify` before submitting changes.

## Commit & Pull Request Guidelines

Run `./mvnw clean verify` locally before committing code or creating a pull request.

History uses descriptive imperative subjects such as “Add SpringDoc configuration and tests” and “Refactor logging to StartupLogger class.” Follow that style and keep commits focused. Pull requests should explain the change, relevant configuration effects, and validation results; link related issues when applicable. Include response examples for API changes.

## Configuration Tips

Swagger is disabled by default and enabled explicitly through the `dev` profile at `/swagger-ui.html`. Do not activate `dev` for production deployments. Keep credentials out of committed YAML; supply them through external configuration or environment variables.

## Logging Guidelines

Use SLF4J with Boot's default Logback. Default and dev profiles use text console logs; prod uses native Logstash JSON console logs. Do not add file logging by default.

- ERROR: unexpected system exceptions, unrecoverable failures, and program defects requiring investigation.
- WARN: recoverable abnormal conditions, such as external-service retries or unusual system states.
- INFO: important application lifecycle and business events, such as startup or completion of significant tasks.
- DEBUG: development troubleshooting without sensitive data.
- TRACE: very fine-grained diagnostics; disabled by default.

Expected `BusinessException` and framework errors mapped to `RequestError` must not log ERROR stacks by default. Ordinary 400/404 responses are not automatically system failures. Unexpected system exceptions returning 500 must log ERROR with a stack trace. Controller return-value validation failures are system errors. Record a full stack once at the designated handling boundary; do not repeat the same exception across Controller, Service, and global handlers.

Use SLF4J parameterized logging, for example `log.info("User created: userId={}", userId)`. Do not actively log passwords, access/refresh tokens, Authorization headers, Cookie/Session credentials, API keys, private keys, other secrets, sensitive request/response data, or unreviewed sensitive business fields. Do not serialize entire unreviewed request objects or directly log raw request URIs/query strings in global exception logs.

Full Throwables can still contain sensitive information in their messages and stacks: removing a URI from the log context does not guarantee secret-free logs. Keep secrets out of internally controlled exception messages. Assess third-party exceptions before logging their original Throwable; where necessary, log a controlled summary and exception type. Do not blanket-suppress system exception stacks or introduce a global regex masking framework, new logging service abstraction, or logging-specific exception hierarchy.

## Request ID Guidelines

HTTP requests use a server-generated UUID v4, response header `X-Request-ID`, and MDC key `requestId`. Never trust or echo a client-provided ID. Keep the ID consistent throughout a synchronous request and reuse the request attribute during ERROR/ASYNC redispatches. Restore any previous MDC value in finally, or remove the key if absent on entry; preserve unrelated MDC fields. Arbitrary async task threads do not inherit this context automatically.

Business logs need not concatenate requestId; the configured log output includes MDC. Do not treat requestId as authentication, add it to `ErrorResponse`, or use it instead of business audit records. Do not add access logging merely to produce an event for every ID.

## REST error contracts

REST clients use the stable `code` for decisions and translate it for users. The default English `message` is for human readers only. Neither `Accept-Language` nor the JVM locale changes the response. Email, notifications and reports may use their own localization when needed.

Keep `ErrorCode`, `BusinessException` and `CommonError` independent of frameworks. Define business errors in Domain with `getCode()` and a safe English `getMessage()`. Use `BusinessException.of(error)` for common errors. Map business errors to HTTP status explicitly in controller using `WebErrorResponses.of`. The global handler treats unmapped business error types as 500 `COMMON_INTERNAL_SERVER_ERROR`. Never expose exception text, validation details, SQL or stack traces.

## Template Scope

Preserve the existing error-code, logging, and Request ID conventions when adding business APIs. Introduce databases, authentication, caches, messaging, and deployment infrastructure only when required by the business; do not add them to the template speculatively.

Keep all example beans dev-only. Mirror layer packages in tests and keep architecture fixtures outside the production root.

## Lightweight layered monolith

One Maven module produces one executable JAR for a single JVM. Use Package by Layer with lightweight DDD and Onion Architecture. Keep Application at the scan root. Place production classes directly in the six packages below, without subpackages. Mark each package with JSpecify `@NullMarked`.

```text
org.example
├── Application
├── shared           ErrorCode, CommonError, BusinessException
├── domain           Order, OrderError, OrderRepository
├── application      OrderApplicationService
├── controller       ExampleController, OrderController
├── infrastructure   InMemoryOrderRepository
└── framework        ErrorResponse, RequestError, WebErrorResponses, WebExceptionHandler,
                     WebExceptionFallbackConfiguration, RequestIdFilter,
                     RequestIdConfiguration, StartupLogger
```

Each layer may reference itself and the listed project packages. Cycles are forbidden.

| Package | Responsibility | Allowed dependencies |
|---|---|---|
| shared | Pure Java contracts and common errors | None |
| domain | Business invariants, domain errors and repository interfaces | shared |
| application | Use cases and transaction boundaries | domain, shared |
| controller | HTTP validation, DTOs and business error mapping | application, domain, framework, shared |
| infrastructure | Repository implementations and external adapters | application, domain, framework, shared |
| framework | Global HTTP errors, request IDs, logging and Spring configuration | shared |

### Add a use case

1. Put business rules and storage contracts in domain. Keep shared and domain independent of Spring, HTTP and databases.
2. Coordinate loading and saving in application. Spring injects InMemoryOrderRepository through OrderRepository. Use `@Service` and transaction annotations where needed. Simple use cases can take parameters and return domain objects. Keep persistence and third-party DTOs in infrastructure.
3. Validate input and map results to HTTP DTOs in controller. Prefer nested public records. Use standalone DTOs only when shared by controllers. Never expose entities directly or call repositories or mappers from controllers.
4. Throw `BusinessException.of(OrderError.QUANTITY_EXCEEDED)` for the order limit. The local handler maps it to 422 and delegates other errors to `WebErrorResponses.from`. Framework handles common errors and safe fallback responses.
5. Add unit and HTTP tests. Run `./mvnw test -Dtest=ArchitectureTest` to check compiled production classes, the dependency matrix and cycles. Layers may be empty. To remove demos, delete both controllers, the order classes and their tests. Remove demo references and OpenAPI assertions from profile, validation and error-code tests. Keep shared framework checks.

### Try the order demo

Start with dev enabled. Data lives in memory until restart. Only dev registers the demo beans. Replace the sample UUID with the ID from the 201 response or follow Location.

```bash
curl -i -H 'Content-Type: application/json' -d '{"productId":"BOOK-001","quantity":2}' http://localhost:8080/examples/orders
curl http://localhost:8080/examples/orders/550e8400-e29b-41d4-a716-446655440000
```

201 / 200

```json
{"id":"550e8400-e29b-41d4-a716-446655440000","productId":"BOOK-001","quantity":2}
```

| HTTP | code |
|---|---|
| 400 | REQUEST_VALIDATION_FAILED / REQUEST_INVALID_REQUEST_BODY / REQUEST_INVALID_PARAMETER_TYPE |
| 404 | COMMON_NOT_FOUND |
| 422 (quantity > 100) | ORDER_QUANTITY_EXCEEDED |

```bash
./mvnw clean verify
java -jar target/spring-app-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```
