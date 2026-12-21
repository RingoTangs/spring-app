# Repository Guidelines

## Project Structure

This repository is a single-module Spring Boot 4.1.4 Web template using Java 21 and Maven. Production code lives in `src/main/java/org/example/`: `Application` is the minimal entry point and `framework/` contains application-wide mechanisms such as `StartupLogger`. Configuration lives in `src/main/resources/`. Tests mirror the application package under `src/test/java/org/example/`. Generated classes, reports, and executable JARs belong in `target/`; do not commit them. There are no frontend assets currently.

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

Use imports unless simple names conflict. Always use braces for conditionals and loops.

## Testing Guidelines

Keep the template suite limited to OrderTest and InventoryTest under the matching domain packages. Use plain JUnit Jupiter without Spring, mocks or shared fixtures. Separate arrange, act and assert with blank lines. Focus each test on one observable behavior. Parameterize boundary inputs that share the same assertions. Check domain errors and unchanged original state where relevant. Run `./mvnw clean verify` before submitting changes.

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

Each `ErrorCode` defines a stable `getCode()`, a safe English `getMessage()` and a non-null `getHttpStatus()`. The only Spring type allowed in shared and domain is `org.springframework.http.HttpStatus`, limited to the error contract, error definitions and the null check in `BusinessException`. This provides type safety without a separate status map. Domain operations never inspect HTTP status or depend on the Spring container.

`WebExceptionHandler` handles MVC binding and validation errors first. `BusinessExceptionHandler` handles `BusinessException`. Use only 4xx statuses for business errors. Other statuses indicate a configuration failure, logged once at ERROR with a sanitized stack trace. The response is 500 `COMMON_INTERNAL_SERVER_ERROR`. Reserve that definition for system failures. Never expose exception text, validation details, SQL or stack traces.

### MVC errors and manual smoke checks

Missing business resources use `COMMON_NOT_FOUND`. The table covers MVC request errors. A 406 may have an empty body when the client rejects JSON. Container errors, failures outside MVC and committed responses may use other formats.

| HTTP | code | message |
|---|---|---|
| 404 | REQUEST_NOT_FOUND | Request resource not found |
| 405 | REQUEST_METHOD_NOT_ALLOWED | Request method not allowed |
| 406 | REQUEST_NOT_ACCEPTABLE | Requested media type is not acceptable |
| 415 | REQUEST_UNSUPPORTED_MEDIA_TYPE | Unsupported media type |

In dev check business 404, route 404, 405 with Allow, 406, 415 with Accept and safe 500 in order. Check X-Request-ID on each response. Only the last request should log an ERROR stack. In default and prod verify /examples/success and /v3/api-docs return 404.

```bash
base=http://localhost:8080
curl -i "$base/examples/business-error"
curl -i "$base/missing"
curl -i -X POST "$base/examples/success"
curl -i -H 'Accept: text/plain' "$base/examples/success"
curl -i -H 'Content-Type: text/plain' -d '{}' "$base/examples/orders"
curl -i "$base/examples/unexpected-error"
```

## Template Scope

Preserve the existing error-code, logging, and Request ID conventions when adding business APIs. Introduce databases, authentication, caches, messaging, and deployment infrastructure only when required by the business; do not add them to the template speculatively.

Keep all example beans dev-only.

## Lightweight layered monolith

One Maven module produces one executable JAR for a single JVM. Use Package by Layer with lightweight DDD and Onion Architecture. Keep Application at the scan root. Use Package by Domain only inside domain. Create exactly one package level per domain and keep the other five layers flat. Keep domains independent and review dependencies during code review. Mark each package with JSpecify `@NullMarked`.

```text
org.example
├── Application
├── shared           ErrorCode, CommonError, BusinessException
├── domain
│   ├── order        Order, OrderError, OrderRepository
│   └── inventory    Inventory, InventoryError, InventoryRepository
├── application      OrderApplicationService, InventoryApplicationService, CheckoutApplicationService
├── controller       ExampleController, OrderController, InventoryController, CheckoutController,
│                    OrderResponse
├── infrastructure   InMemoryOrderRepository, InMemoryInventoryRepository
└── framework        ErrorResponse, RequestError, WebExceptionHandler,
                     BusinessExceptionHandler, FallbackExceptionResolver,
                     RequestIdFilter,
                     RequestIdConfiguration, StartupLogger
```

Each layer may reference itself and the listed project packages. Cycles are forbidden.

| Package | Responsibility | Allowed dependencies |
|---|---|---|
| shared | Shared contracts and common errors | None |
| domain | Business invariants, domain errors and repository interfaces | shared |
| application | Use cases and transaction boundaries | domain, shared |
| controller | HTTP validation and DTOs | application, domain, framework, shared |
| infrastructure | Repository implementations and external adapters | application, domain, framework, shared |
| framework | Global HTTP errors, request IDs, logging and Spring configuration | shared |

### Add a use case

1. Put business rules and storage contracts in domain. Keep Spring mechanisms and database access out of business logic.
2. Coordinate loading and saving in application. Spring injects InMemoryOrderRepository through OrderRepository. Use `@Service` and transaction annotations where needed. Simple use cases can take parameters and return domain objects. Keep persistence and third-party DTOs in infrastructure.
3. Validate input and map results to HTTP DTOs in controller. Prefer nested public records. Use standalone DTOs only when shared by controllers. Never expose entities directly or call repositories or mappers from controllers.
4. Throw `BusinessException.of(OrderError.QUANTITY_EXCEEDED)` for the order limit. The enum declares `HttpStatus.UNPROCESSABLE_CONTENT` and the global handler returns 422.
5. Run `./mvnw test` for the two JUnit Jupiter domain tests, `OrderTest` and `InventoryTest`. They cover order transitions, inventory changes and quantity limits without starting Spring. Review layer dependencies and cycles manually. When removing the demos, remove their controllers, DTOs, services, adapters, domains and tests together.

### Domain behavior and orchestration

An anemic model leaves callers to check state and assign fields. Here immutable objects enforce their own rules and return new snapshots. Only a PENDING order (1–100 items) can call `confirm()` or `cancel()`. CONFIRMED and CANCELLED are terminal. Inventory starts at zero or above. Replenishment and deduction require positive amounts. Inventory rejects overflow and insufficient stock.

Controllers enter through application services. OrderApplicationService loads, cancels and saves an order. InventoryApplicationService initializes stock once per product and coordinates replenishment. Each domain owns its repository interface. Spring injects the in-memory implementations. CheckoutApplicationService loads the order, calls `confirm()`, loads inventory by the order’s product ID and calls `deduct(quantity)`. Only after both behaviors succeed does it save inventory and order. The domains never import each other.

Business validation failures leave both snapshots intact. Sequential repeat checkout returns 409. Separate map writes have no shared transaction or rollback. A write failure can leave partial changes and concurrent operations can lose updates. For production use a real transaction boundary and concurrency controls. Restart clears data.

### Try checkout in dev

Use a fresh product ID. Replace ORDER_ID with the returned ID. Creation and lookup now include `status` alongside the original fields. Strict clients must accept this addition. To cancel a separate pending order use `POST /examples/orders/{id}/cancel`.

```bash
base=http://localhost:8080/examples
curl -i -H 'Content-Type: application/json' -d '{"productId":"BOOK-001","quantity":1}' "$base/inventory"
curl -i -H 'Content-Type: application/json' -d '{"productId":"BOOK-001","quantity":2}' "$base/orders"
curl -i -X POST "$base/checkout/ORDER_ID"  # 409
curl -i -H 'Content-Type: application/json' -d '{"productId":"BOOK-001","quantity":1}' "$base/inventory/replenish"
curl -i -X POST "$base/checkout/ORDER_ID"  # 200
curl "$base/orders/ORDER_ID"
curl "$base/inventory?productId=BOOK-001"
```

```json
{"id":"550e8400-e29b-41d4-a716-446655440000","productId":"BOOK-001","quantity":2,"status":"CONFIRMED"}
```

| HTTP | code |
|---|---|
| 400 | REQUEST_VALIDATION_FAILED / REQUEST_INVALID_REQUEST_BODY / REQUEST_INVALID_PARAMETER_TYPE / REQUEST_MISSING_PARAMETER |
| 404 | COMMON_NOT_FOUND / INVENTORY_NOT_FOUND |
| 409 | ORDER_INVALID_STATE / INVENTORY_ALREADY_EXISTS / INVENTORY_INSUFFICIENT |
| 422 | ORDER_QUANTITY_EXCEEDED / INVENTORY_INVALID_QUANTITY / INVENTORY_QUANTITY_OVERFLOW |

```bash
./mvnw clean verify
java -jar target/spring-app-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

### Remove the original demos

Before adding your own business code, keep Application, shared, framework and resources. Delete domain, application, controller, infrastructure and both demo domain tests, including empty directories. Run `./mvnw clean verify` and start dev. Verify example routes return 404 and OpenAPI still loads. Recreate packages as needed with `@NullMarked`.

Prefer the Boot BOM. Override versions only when needed. Check the resolved tree on Parent upgrades to avoid downgrades and remove redundant overrides. Avoid promoting transitive dependencies just to pin versions. Review weekly Maven and GitHub Actions updates manually. Recheck version overrides when upgrading Boot.
