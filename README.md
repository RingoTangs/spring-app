# Spring App

English | [简体中文](README.zh-CN.md)

![Java 21](https://img.shields.io/badge/Java-21-blue)
![Spring Boot 4.1.4](https://img.shields.io/badge/Spring%20Boot-4.1.4-green)
[![CI](https://github.com/RingoTangs/spring-app/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/RingoTangs/spring-app/actions/workflows/ci.yml)

Build REST APIs with a single Spring Boot application. The order and inventory examples show how to keep business rules in domain objects and coordinate them in application services.

**Stack:** Java 21 · Spring Boot 4.1.4 · Maven Wrapper 3.9.15

## Core Features

| Area | Features |
| --- | --- |
| Architecture | Single Maven module, one executable JAR, lightweight Onion Architecture and DDD |
| Domain | Immutable models, repository interfaces and cross-domain checkout |
| Web | Spring MVC, Jakarta Validation, stable error codes and dev-only Swagger UI / OpenAPI |
| Logging | SLF4J, Logback, Request ID, MDC and JSON in production |
| Tooling | JSpecify, JUnit Jupiter, Spotless, Maven Enforcer, GitHub Actions and Dependabot |

Add databases, authentication/authorization, caches, messaging, audit storage, Docker deployment, and distributed tracing only as required by your business; these are not bundled with the template.

## Quick Start

Install JDK 21. The included Wrapper downloads Maven; a separate Maven installation is not required.

On Windows, use `mvnw.cmd` instead of `./mvnw` (`.\mvnw.cmd` in PowerShell).

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

The default port is **8080**. With dev enabled:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI: <http://localhost:8080/v3/api-docs>
- Example endpoint: <http://localhost:8080/examples/success>

```bash
curl http://localhost:8080/examples/success
# {"message":"Hello World!"}
```

### Build and run the JAR

Stop the previous process before reusing port 8080.

```bash
./mvnw clean verify
java -jar target/spring-app-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

## Create a Project from This Template

1. Use GitHub's **Use this template** option when enabled, or copy the code into a new repository.
2. Update project coordinates, `name`, and `description` in `pom.xml` (preserve the Boot parent), `spring.application.name` in `src/main/resources/application.yml`, and the `org.example` package. Rename source and test packages together, including imports and `package-info.java`; keep `Application` at an appropriate component-scan root.
3. Replace or remove the dev examples as needed, updating domain tests and README content. Update repository links, the CI badge and the JAR name after renaming.
4. Run `./mvnw clean verify`, then start with the intended profile and check its behavior. This repository does not automatically rename your project.

### Remove the original demos

Only remove entire packages before adding your own business code.

| Keep | Remove |
|---|---|
| `Application.java`, `shared`, `framework`, resources | `domain`, `application`, `controller`, `infrastructure`, both demo tests and empty directories |

Run `./mvnw clean verify` and start dev. Verify example routes return 404 and OpenAPI still loads. Recreate packages as needed with `@NullMarked`.

## Architecture

One Maven module produces one executable JAR for a single JVM. Use Package by Layer with lightweight DDD and Onion Architecture. Keep Application at the scan root. Use Package by Domain only inside domain. Create exactly one package level per domain and keep the other five layers flat. Keep domains independent and review dependencies during code review. Mark business and framework packages with JSpecify `@NullMarked`.

```text
src/main/java/org/example
├── Application.java
├── shared
├── domain
│   ├── order
│   └── inventory
├── application
├── controller
├── infrastructure
└── framework
```

Arrows show the main source dependencies. The table lists all allowed dependencies.

```mermaid
flowchart TD
    Controller --> Application
    Controller --> Framework
    Application --> Domain
    Infrastructure --> Domain
    Infrastructure --> Application
    Infrastructure --> Framework
    Domain --> Shared
    Framework --> Shared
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

### Domain behavior and orchestration

An anemic model leaves callers to check state and assign fields. Here immutable objects enforce their own rules and return new snapshots. Only a PENDING order (1–100 items) can call `confirm()` or `cancel()`. CONFIRMED and CANCELLED are terminal. Inventory starts at zero or above. Replenishment and deduction require positive amounts. Inventory rejects overflow and insufficient stock.

```java
Order confirmed = order.confirm();
Inventory remaining = inventory.deduct(order.quantity());
```

Controllers enter through application services. OrderApplicationService loads, cancels and saves an order. InventoryApplicationService initializes stock once per product and coordinates replenishment. Dependency inversion keeps the storage contract in the domain. Application services depend on repository interfaces, and Spring injects the in-memory implementations at runtime. CheckoutApplicationService loads the order, calls `confirm()`, loads inventory by the order’s product ID and calls `deduct(quantity)`. Only after both behaviors succeed does it save inventory and order. The domains never import each other.

### Add a use case

1. Put business rules and storage contracts in domain. Keep Spring mechanisms and database access out of business logic.
2. Coordinate loading and saving in application. Spring injects InMemoryOrderRepository through OrderRepository. Use `@Service` and transaction annotations where needed. Simple use cases can take parameters and return domain objects. Keep persistence and third-party DTOs in infrastructure.
3. Validate input and map results to HTTP DTOs in controller. Prefer nested public records. Use standalone DTOs only when shared by controllers. Never expose entities directly or call repositories or mappers from controllers.
4. Throw `BusinessException.of(OrderError.QUANTITY_EXCEEDED)` for the order limit. The enum declares `HttpStatus.UNPROCESSABLE_CONTENT` and the global handler returns 422.

For example, a user feature could use these paths. Create only the classes you need.

```text
domain/user/User.java
domain/user/UserError.java
domain/user/UserRepository.java
application/UserApplicationService.java
controller/UserController.java
infrastructure/InMemoryUserRepository.java
```

## Environment Profiles

| Profile | Swagger / Example endpoints | Console logs |
|---|---|---|
| Default | Disabled | Text |
| dev | Enabled | Text |
| prod | Disabled | JSON |

All demo controllers, application services and in-memory repositories require the dev profile. Swagger is enabled by the dev configuration. Never activate dev in production. The application does not reject dev and prod together. Production logs use Logstash JSON on the console. File logging is off by default.

## REST API conventions

### Input validation

Successful requests return response DTOs directly. Jakarta Validation rejects negative initial stock and nonpositive replenishment amounts with HTTP 400 before the domain can raise INVENTORY_INVALID_QUANTITY (422).

| HTTP | Code | Example |
| --- | --- | --- |
| 400 | `REQUEST_INVALID_REQUEST_BODY` | Malformed JSON |
| 400 | `REQUEST_INVALID_PARAMETER_TYPE` | Invalid UUID |
| 400 | `REQUEST_VALIDATION_FAILED` | Negative initial stock |
| 404 | `COMMON_NOT_FOUND` | Missing order |
| 404 | `INVENTORY_NOT_FOUND` | Missing inventory |
| 409 | `INVENTORY_INSUFFICIENT` | Insufficient stock |
| 422 | `ORDER_QUANTITY_EXCEEDED` | More than 100 items |

### Error responses

Unified error responses contain only `code` and `message`:

```json
{
  "code": "COMMON_NOT_FOUND",
  "message": "Resource not found"
}
```

REST clients use the stable `code` for decisions and translate it for users. The default English `message` is for human readers only. Neither `Accept-Language` nor the JVM locale changes the response. Email, notifications and reports may use their own localization when needed.

Each `ErrorCode` defines a stable `getCode()`, a safe English `getMessage()` and a non-null `getHttpStatus()`. The only Spring type allowed in shared and domain is `org.springframework.http.HttpStatus`, limited to the error contract, error definitions and the null check in `BusinessException`. This provides type safety without a separate status map. Domain operations never inspect HTTP status or depend on the Spring container.

The table covers MVC request errors. A 406 may have an empty body when the client rejects JSON. Container errors, failures outside MVC and committed responses may use other formats.

| HTTP | code | message |
|---|---|---|
| 404 | REQUEST_NOT_FOUND | Request resource not found |
| 405 | REQUEST_METHOD_NOT_ALLOWED | Request method not allowed |
| 406 | REQUEST_NOT_ACCEPTABLE | Requested media type is not acceptable |
| 415 | REQUEST_UNSUPPORTED_MEDIA_TYPE | Unsupported media type |

### Exception handling

| Component | Responsibility |
| --- | --- |
| ErrorCode | Code, English message and HTTP status |
| BusinessException | Carries the business error |
| WebExceptionHandler | MVC errors and validation |
| BusinessExceptionHandler | Business exceptions |
| FallbackExceptionResolver | Logs unhandled MVC exceptions and writes a safe 500 if possible |
| ErrorResponse | JSON error body |
| RequestError | HTTP request errors |

`WebExceptionHandler` handles MVC binding and validation errors first. `BusinessExceptionHandler` handles `BusinessException`. Use only 4xx statuses for business errors. Other statuses indicate a configuration failure, logged once at ERROR with a sanitized stack trace. The response is 500 `COMMON_INTERNAL_SERVER_ERROR`. Reserve that definition for system failures. Never expose exception text, validation details, SQL or stack traces.

### Request ID

The server generates a UUID v4 Request ID and returns it in `X-Request-ID` for successful responses and errors handled by the application. Use this header to correlate existing logs; client-provided IDs are ignored. It is not an authentication credential. Cross-origin browser clients require this header to be exposed under the application's CORS policy.

```http
X-Request-ID: 550e8400-e29b-41d4-a716-446655440000
```

## Development examples

### Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/examples/success` | Success |
| GET | `/examples/business-error` | Business error |
| GET | `/examples/unexpected-error` | Unexpected error |
| GET | `/examples/validation/query?age=18` | Query validation |
| POST | `/examples/validation/body` | Body validation |
| POST | `/examples/orders` | Create order |
| GET | `/examples/orders/{id}` | Find order |
| POST | `/examples/orders/{id}/cancel` | Cancel order |
| POST | `/examples/inventory` | Initialize stock |
| GET | `/examples/inventory?productId=BOOK-001` | Find stock |
| POST | `/examples/inventory/replenish` | Replenish stock |
| POST | `/examples/checkout/{orderId}` | Checkout |

### Try checkout in dev

Use a fresh product ID throughout. Replace ORDER_ID with the ID from the 201 order response. The first checkout fails with 409. After replenishment the same order is confirmed and stock reaches zero.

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

### In-memory limitations

Business validation failures leave both snapshots intact. Sequential repeat checkout returns 409. Separate map writes have no shared transaction or rollback. A write failure can leave partial changes and concurrent operations can lose updates. For production use a real transaction boundary and concurrency controls. Restart clears data.

## Testing and build

| Command | Purpose |
| --- | --- |
| `./mvnw clean verify` | Build, test, package and check formatting |
| `./mvnw test` | Run unit tests |
| `./mvnw spotless:apply` | Format Java sources |
| `./mvnw spotless:check` | Check formatting |
| `./mvnw dependency:tree` | Inspect dependencies |

### Unit tests

OrderTest and InventoryTest use plain JUnit Jupiter to check state transitions, quantity limits and stock changes without Spring. Review layer dependencies and cycles manually.

```text
src/test/java/org/example/domain
├── order/OrderTest.java
└── inventory/InventoryTest.java
```

### HTTP smoke checks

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

## Maintenance

Use SLF4J with Logback. Keep secrets out of logs. Spotless uses Google Java Format (AOSP). Maven Enforcer requires JDK 21 and Maven 3.9.x.

Prefer the Spring Boot BOM and revisit overrides on upgrades. Dependabot checks Maven and GitHub Actions weekly.

See [AGENTS.md](AGENTS.md) for development and logging conventions. Run `./mvnw clean verify` before committing or opening a PR; CI runs the same checks on main pushes, PRs targeting main, and manual dispatch.
