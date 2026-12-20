# Spring App

English | [简体中文](README.zh-CN.md)

A lightweight Spring Boot REST API template with common backend foundations, without prescribing a database, authentication system, or deployment architecture.

**Stack:** Java 21 · Spring Boot 4.1.1 · Maven Wrapper 3.9.15

## Core Features

- Spring MVC and Jakarta Validation for HTTP APIs and request validation.
- Unified error codes and BusinessException, with stable codes and default English messages.
- Development-only Swagger UI and OpenAPI documentation.
- SLF4J + Logback, production JSON console logs, and Request ID correlation.
- JUnit, MockMvc, Spotless, and GitHub Actions CI.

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

Keep `ErrorCode`, `BusinessException` and `CommonError` independent of frameworks. Define module errors in Domain with `getCode()` and a safe English `getMessage()`. Use `BusinessException.of(error)` for common errors. Map module exceptions to HTTP status explicitly in Interfaces using `WebErrorResponses.of`. The global handler treats unmapped business error types as 500 `COMMON_INTERNAL_SERVER_ERROR`. Never expose exception text, validation details, SQL or stack traces.

The server generates a Request ID and returns it in `X-Request-ID` for successful responses and errors handled by the application. Use this header to correlate existing logs; client-provided IDs are ignored. It is not an authentication credential. Cross-origin browser clients require this header to be exposed under the application's CORS policy.

See [AGENTS.md](AGENTS.md) for development and logging conventions. Run `./mvnw clean verify` before committing or opening a PR; CI runs the same checks on main pushes, PRs targeting main, and manual dispatch.

## Create a Project from This Template

1. Use GitHub's **Use this template** option when enabled, or copy the code into a new repository.
2. Update project coordinates, `name`, and `description` in `pom.xml` (preserve the Boot parent), `spring.application.name` in `src/main/resources/application.yml`, and the `org.example` package. Rename source and test packages together, including imports and `package-info.java`; keep `Application` at an appropriate component-scan root.
3. Replace or remove the dev examples as needed, updating related tests, OpenAPI assertions, and README content.
4. Run `./mvnw clean verify`, then start with the intended profile and check its behavior. This repository does not automatically rename your project.

Add databases, authentication/authorization, caches, messaging, audit storage, Docker deployment, and distributed tracing only as required by your business; these are not bundled with the template.

## Modular monolith

One Maven module produces one executable JAR running in one JVM. Package by Feature keeps changes to a business capability together. The dev-only Web demo illustrates HTTP conventions. The order module demonstrates Onion Architecture.

```text
org.example
├── Application
├── shared
│   ├── kernel.error              ErrorCode, BusinessException, CommonError
│   └── infrastructure
│       ├── logging               StartupLogger
│       └── web
│           ├── demo              ExampleController
│           ├── error             ErrorResponse, RequestError, WebExceptionHandler
│           └── requestid         RequestIdFilter, RequestIdConfiguration
└── modules
    └── order
        ├── domain                Order, OrderRepository, OrderError, OrderQuantityExceededException
        ├── application           OrderApplicationService
        ├── infrastructure        InMemoryOrderRepository
        └── interfaces            OrderController, OrderExceptionHandler, CreateOrderRequest, OrderResponse
```

Modules may depend on the pure Java kernel. Keep the kernel independent of infrastructure and shared code independent of modules. Never depend on the Web demo from outside its package. ArchUnit checks layer boundaries and cycles between packages and modules. Place classes directly in their layer until distinct responsibilities justify subpackages. Update Java imports and logger category filters to match the tree when migrating.

### Add a module

1. Create `modules.<feature>` under the application root. Add only packages you need and mark each production package with JSpecify `@NullMarked`.
2. Put invariants in pure Java domain objects. Define repository interfaces in Domain so business requirements determine the storage contract. Keep HTTP, Spring, SQL, ORM and `RequestError` and `ErrorResponse` outside Domain.
3. Coordinate use cases in Application. Inject domain repositories or application ports. Spring service annotations and application-level transactions are allowed when needed. Implement ports in Infrastructure and map persistence objects there.
4. In Interfaces validate requests, call application services and map results to response DTOs. Map domain exceptions to HTTP status codes and default English responses here. Follow `OrderExceptionHandler`. Keep shared Web plumbing in `shared.infrastructure.web`. Reserve `shared.kernel` for genuinely shared pure concepts.
5. Expose cross-module contracts and event payloads only in the owning module’s `api` package. Implement contracts in Application. Keep internals private to the module and avoid cycles. Ordinary Spring events alone guarantee neither durable delivery nor handling after commit.
6. Add domain, service, adapter and HTTP tests. Run `./mvnw test -Dtest=ArchitectureTest` to check compiled production dependencies and violation fixtures. Both test and verify run these checks. If removing all demos, introduce your first module before running the production module presence assertion.

Source dependencies flow from Interfaces through Application to Domain. Infrastructure depends on Domain or application ports. At runtime Spring injects InMemoryOrderRepository into OrderApplicationService through OrderRepository.

ArchUnit checks layers, shared dependencies, API boundaries and cycles with test-only dependencies. Revisit Spring Modulith 2.1 for Boot 4.1 if module integration tests, generated documentation or persistent event publication become necessary. Its default direct-subpackage discovery needs customization for nested modules and named API interfaces. Consolidate overlapping verification then.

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
