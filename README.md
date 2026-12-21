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

Keep `ErrorCode`, `BusinessException` and `CommonError` independent of frameworks. Define business errors in Domain with `getCode()` and a safe English `getMessage()`. Use `BusinessException.of(error)` for common errors. Map business errors to HTTP status explicitly in controller using `WebErrorResponses.of`. The global handler treats unmapped business error types as 500 `COMMON_INTERNAL_SERVER_ERROR`. Never expose exception text, validation details, SQL or stack traces.

The server generates a Request ID and returns it in `X-Request-ID` for successful responses and errors handled by the application. Use this header to correlate existing logs; client-provided IDs are ignored. It is not an authentication credential. Cross-origin browser clients require this header to be exposed under the application's CORS policy.

See [AGENTS.md](AGENTS.md) for development and logging conventions. Run `./mvnw clean verify` before committing or opening a PR; CI runs the same checks on main pushes, PRs targeting main, and manual dispatch.

## Create a Project from This Template

1. Use GitHub's **Use this template** option when enabled, or copy the code into a new repository.
2. Update project coordinates, `name`, and `description` in `pom.xml` (preserve the Boot parent), `spring.application.name` in `src/main/resources/application.yml`, and the `org.example` package. Rename source and test packages together, including imports and `package-info.java`; keep `Application` at an appropriate component-scan root.
3. Replace or remove the dev examples as needed, updating related tests, OpenAPI assertions, and README content.
4. Run `./mvnw clean verify`, then start with the intended profile and check its behavior. This repository does not automatically rename your project.

Add databases, authentication/authorization, caches, messaging, audit storage, Docker deployment, and distributed tracing only as required by your business; these are not bundled with the template.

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
