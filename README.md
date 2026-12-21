# Spring App

English | [简体中文](README.zh-CN.md)

A lightweight Spring Boot REST API template with common backend foundations, without prescribing a database, authentication system, or deployment architecture.

**Stack:** Java 21 · Spring Boot 4.1.1 · Maven Wrapper 3.9.15

## Core Features

- Spring MVC and Jakarta Validation for HTTP APIs and request validation.
- Unified error codes and BusinessException, with stable codes and default English messages.
- Development-only Swagger UI and OpenAPI documentation.
- SLF4J + Logback, production JSON console logs, and Request ID correlation.
- JUnit Jupiter domain tests, Spotless, and GitHub Actions CI.

## Quick Start

Install JDK 21. The included Wrapper downloads Maven; a separate Maven installation is not required.

```bash
./mvnw clean verify
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

The default port is **8080**. With dev enabled:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI: <http://localhost:8080/v3/api-docs>
- Example endpoint: <http://localhost:8080/examples/success>

On Windows, use `mvnw.cmd` instead of `./mvnw` (`.\mvnw.cmd` in PowerShell).

## Environment Profiles

| Profile | Swagger / Example endpoints | Console logs |
|---|---|---|
| Default | Disabled | Text |
| dev | Enabled | Text |
| prod | Disabled | JSON |

`ExampleController` and Swagger are enabled only in dev. Never activate dev in production, including together with prod. Production logs use the Logstash JSON format and are written to the console; log files are not created by default.

## API Conventions

Unified error responses contain only `code` and `message`:

```json
{
  "code": "COMMON_NOT_FOUND",
  "message": "Resource not found"
}
```

REST clients use the stable `code` for decisions and translate it for users. The default English `message` is for human readers only. Neither `Accept-Language` nor the JVM locale changes the response. Email, notifications and reports may use their own localization when needed.

Each `ErrorCode` defines a stable `getCode()`, a safe English `getMessage()` and a non-null `getHttpStatus()`. The only Spring type allowed in shared and domain is `org.springframework.http.HttpStatus`, limited to the error contract, error definitions and the null check in `BusinessException`. This provides type safety without a separate status map. Domain operations never inspect HTTP status or depend on the Spring container.

`WebExceptionHandler` handles MVC binding and validation errors first. `BusinessExceptionHandler` handles `BusinessException`. Use only 4xx statuses for business errors. Other statuses indicate a configuration failure, logged once at ERROR with a sanitized stack trace. The response is 500 `COMMON_INTERNAL_SERVER_ERROR`. Reserve that definition for system failures. Never expose exception text, validation details, SQL or stack traces.

The server generates a Request ID and returns it in `X-Request-ID` for successful responses and errors handled by the application. Use this header to correlate existing logs; client-provided IDs are ignored. It is not an authentication credential. Cross-origin browser clients require this header to be exposed under the application's CORS policy.

See [AGENTS.md](AGENTS.md) for development and logging conventions. Run `./mvnw clean verify` before committing or opening a PR; CI runs the same checks on main pushes, PRs targeting main, and manual dispatch.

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

## Create a Project from This Template

1. Use GitHub's **Use this template** option when enabled, or copy the code into a new repository.
2. Update project coordinates, `name`, and `description` in `pom.xml` (preserve the Boot parent), `spring.application.name` in `src/main/resources/application.yml`, and the `org.example` package. Rename source and test packages together, including imports and `package-info.java`; keep `Application` at an appropriate component-scan root.
3. Replace or remove the dev examples as needed, updating domain tests and README content.
4. Run `./mvnw clean verify`, then start with the intended profile and check its behavior. This repository does not automatically rename your project.

Add databases, authentication/authorization, caches, messaging, audit storage, Docker deployment, and distributed tracing only as required by your business; these are not bundled with the template.

### Remove the original demos

Before adding your own business code, keep Application, shared, framework and resources. Delete domain, application, controller, infrastructure and both demo domain tests, including empty directories. Run `./mvnw clean verify` and start dev. Verify example routes return 404 and OpenAPI still loads. Recreate packages as needed with `@NullMarked`.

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
