# Spring App

[English](README.md) | 简体中文

![Java 21](https://img.shields.io/badge/Java-21-blue)
![Spring Boot 4.1.4](https://img.shields.io/badge/Spring%20Boot-4.1.4-green)
[![CI](https://github.com/RingoTangs/spring-app/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/RingoTangs/spring-app/actions/workflows/ci.yml)

用一个 Spring Boot 单体应用开发 REST API。订单和库存示例演示如何用领域对象维护业务规则，通过应用服务协调多个领域。

**技术栈：** Java 21 · Spring Boot 4.1.4 · Maven Wrapper 3.9.15

## 核心能力

| 类别 | 能力 |
| --- | --- |
| Architecture | 单 Maven 模块、单可执行 JAR、轻量级洋葱架构与 DDD |
| Domain | 不可变充血模型、仓储接口与跨领域结算 |
| Web | Spring MVC、Jakarta Validation、稳定错误码和仅 dev 启用的 Swagger UI / OpenAPI |
| Logging | SLF4J、Logback、Request ID、MDC 和生产 JSON 日志 |
| Tooling | JSpecify、JUnit Jupiter、Spotless、Maven Enforcer、GitHub Actions 和 Dependabot |

数据库、认证授权、缓存、消息队列、审计存储、Docker 部署及分布式追踪由实际业务按需引入，模板未内置这些组件。

## 快速开始

安装 JDK 21。项目提供的 Wrapper 会下载 Maven，无需单独安装 Maven。

Windows 使用 `mvnw.cmd` 替代 `./mvnw`，PowerShell 使用 `.\mvnw.cmd`。

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

默认端口为 **8080**。启用 dev 后可访问：

- Swagger UI：<http://localhost:8080/swagger-ui.html>
- OpenAPI：<http://localhost:8080/v3/api-docs>
- 示例接口：<http://localhost:8080/examples/success>

```bash
curl http://localhost:8080/examples/success
# {"message":"Hello World!"}
```

### 构建并运行 JAR

先停止占用 8080 端口的开发进程。

```bash
./mvnw clean verify
java -jar target/spring-app-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

## 从模板创建项目

1. 仓库已启用模板功能时，使用 GitHub 的 **Use this template**，或将代码复制到新仓库。
2. 修改 `pom.xml` 的项目坐标、`name`、`description`（保留 Boot parent），`src/main/resources/application.yml` 的 `spring.application.name`，以及 `org.example` 包名。同步修改源码和测试包、导入及 `package-info.java`，保持 `Application` 位于合适的组件扫描根包。
3. 按业务需要替换或删除 dev 示例，同步调整领域测试和 README 内容。重命名后更新仓库链接、CI 徽章和示例 JAR 名称。
4. 执行 `./mvnw clean verify`，再以目标 Profile 启动检查。本仓库不会自动重命名项目。

### 移除原始示例

仅在尚未添加真实业务代码时，才可整体删除示例包。

| 保留 | 移除 |
|---|---|
| `Application.java`、`shared`、`framework`、资源配置 | `domain`、`application`、`controller`、`infrastructure`、两个示例测试和空目录 |

运行 `./mvnw clean verify` 并启动 dev，确认示例路径返回 404 且 OpenAPI 仍可加载。新增领域时按需恢复包并添加 `@NullMarked`。

## 项目架构

单个 Maven 模块生成一个可执行 JAR，在单个 JVM 中运行。按层组织代码，采用轻量级 DDD 和洋葱架构。Application 位于扫描根包，仅 domain 内按领域分包（Package by Domain），每个领域只建一级包，其余五层保持扁平。领域间禁止直接依赖，代码审查时检查依赖方向。业务和框架代码所在的包使用 JSpecify `@NullMarked`。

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

箭头表示主要源码依赖方向，完整规则见下表。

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

每层允许依赖自身和表中列出的项目包，禁止循环依赖。

| 包 | 职责 | 允许依赖 |
|---|---|---|
| shared | 公共契约和通用错误 | 无 |
| domain | 业务不变量、领域错误和仓储接口 | shared |
| application | 用例编排和事务边界 | domain, shared |
| controller | HTTP 校验与 DTO | application, domain, framework, shared |
| infrastructure | 仓储实现和外部适配器 | application, domain, framework, shared |
| framework | 全局 HTTP 错误、请求 ID、日志和 Spring 配置 | shared |

### 领域行为与业务编排

贫血模型将状态判断和字段修改交给调用方。这里的充血模型由不可变对象自行维护规则并返回新快照。只有 PENDING 订单（1–100 件）能通过 `confirm()` 或 `cancel()` 流转，CONFIRMED 和 CANCELLED 均为终态。初始库存允许为零，补货和扣减数量必须为正，库存拒绝溢出和超额扣减。

```java
Order confirmed = order.confirm();
Inventory remaining = inventory.deduct(order.quantity());
```

Controller 通过应用服务进入业务用例。OrderApplicationService 加载、取消并保存订单。InventoryApplicationService 按商品初始化一次库存并编排补货。仓储采用依赖倒置。各领域定义仓储接口，应用服务依赖接口，Spring 在运行时注入内存实现。CheckoutApplicationService 加载订单并执行 `confirm()`，按订单商品编号加载库存并执行 `deduct(quantity)`。两项行为全部成功后，依次保存库存和订单。两个领域禁止相互引用。

### 新增用例

1. 在 domain 定义业务规则和仓储契约。业务逻辑不依赖 Spring 机制和数据库。
2. 在 application 编排加载和保存。Spring 通过 OrderRepository 注入 InMemoryOrderRepository。按需使用 `@Service` 和事务注解。简单用例可直接接收参数并返回领域对象。持久化对象与第三方 DTO 放在 infrastructure。
3. 在 controller 校验输入并转换为 HTTP DTO，优先使用内部 public record。仅在跨控制器复用时创建独立 DTO。禁止直接返回实体或从控制器调用仓储及 Mapper。
4. 使用 `BusinessException.of(OrderError.QUANTITY_EXCEEDED)` 抛出超限错误。该枚举项声明 `HttpStatus.UNPROCESSABLE_CONTENT`，全局处理器据此返回 422。

例如，用户管理功能可按以下路径组织。仅创建实际需要的类。

```text
domain/user/User.java
domain/user/UserError.java
domain/user/UserRepository.java
application/UserApplicationService.java
controller/UserController.java
infrastructure/InMemoryUserRepository.java
```

## 环境配置

| Profile | Swagger / 示例接口 | 控制台日志 |
|---|---|---|
| 默认 | 关闭 | 文本 |
| dev | 开启 | 文本 |
| prod | 关闭 | JSON |

所有示例控制器、应用服务和内存仓储均需激活 dev，Swagger 由 dev 配置开启。生产环境禁止激活 dev。应用不会自动拒绝同时激活 dev 和 prod。生产日志使用 Logstash JSON 格式输出至控制台，默认不开启文件日志。

## REST API 规范

### 请求参数校验

成功请求直接返回响应 DTO。初始化库存为负数或补货量非正数时，Jakarta Validation 会先返回 400，通常不会触发领域错误 INVENTORY_INVALID_QUANTITY（422）。

| HTTP | 错误码 | 示例 |
| --- | --- | --- |
| 400 | `REQUEST_INVALID_REQUEST_BODY` | JSON 格式错误 |
| 400 | `REQUEST_INVALID_PARAMETER_TYPE` | UUID 格式错误 |
| 400 | `REQUEST_VALIDATION_FAILED` | 初始库存为负数 |
| 404 | `COMMON_NOT_FOUND` | 订单不存在 |
| 404 | `INVENTORY_NOT_FOUND` | 库存不存在 |
| 409 | `INVENTORY_INSUFFICIENT` | 库存不足 |
| 422 | `ORDER_QUANTITY_EXCEEDED` | 订单数量超过 100 |

### 错误响应

统一错误响应仅包含 `code` 和 `message`：

```json
{
  "code": "COMMON_NOT_FOUND",
  "message": "Resource not found"
}
```

客户端依据稳定的 `code` 进行业务判断并自行实现国际化。`message` 是供人阅读的默认英文描述，不作为判断依据。`Accept-Language` 和 JVM Locale 均不改变响应。邮件、通知和报表等业务场景可按需引入国际化。

每个 `ErrorCode` 定义稳定的 `getCode()`、安全的英文 `getMessage()` 和非空的 `getHttpStatus()`。shared 和 domain 仅允许使用 Spring 的 `org.springframework.http.HttpStatus`，用于错误契约、错误定义和 `BusinessException` 非空检查。这个取舍让状态具有类型约束，新增错误无需维护映射表。领域操作不判断 HTTP 状态，也不依赖 Spring 容器。

下表适用于 MVC 处理的请求错误。客户端拒绝 JSON 时，406 可为空响应体。容器错误、MVC 之外的异常和已提交的响应不保证使用此格式。

| HTTP | code | message |
|---|---|---|
| 404 | REQUEST_NOT_FOUND | Request resource not found |
| 405 | REQUEST_METHOD_NOT_ALLOWED | Request method not allowed |
| 406 | REQUEST_NOT_ACCEPTABLE | Requested media type is not acceptable |
| 415 | REQUEST_UNSUPPORTED_MEDIA_TYPE | Unsupported media type |

### 异常处理机制

| 组件 | 职责 |
| --- | --- |
| ErrorCode | 错误码、英文消息和 HTTP 状态 |
| BusinessException | 携带业务错误 |
| WebExceptionHandler | MVC 请求与校验异常 |
| BusinessExceptionHandler | 业务异常 |
| FallbackExceptionResolver | 记录 MVC 未处理异常，在响应允许时返回安全的 500 |
| ErrorResponse | JSON 错误响应体 |
| RequestError | HTTP 请求错误定义 |

`WebExceptionHandler` 优先处理 MVC 绑定和校验异常。`BusinessExceptionHandler` 统一处理 `BusinessException`。正常业务错误只能使用 4xx。其他状态属于配置错误，记录一次带安全堆栈的 ERROR 日志并返回 500 `COMMON_INTERNAL_SERVER_ERROR`。该公共错误仅供系统兜底使用。禁止向客户端暴露异常原文、校验细节、SQL 或堆栈。

### Request ID

服务端生成 UUID v4 Request ID，通过成功响应及应用处理的错误响应头 `X-Request-ID` 返回，用于关联已有日志；客户端传入的 ID 不被信任。它不是身份凭证。浏览器跨域读取时，需按应用的 CORS 策略暴露该响应头。

```http
X-Request-ID: 550e8400-e29b-41d4-a716-446655440000
```

## 开发示例

### 示例接口

| 方法 | 路径 | 功能 |
| --- | --- | --- |
| GET | `/examples/success` | 正常响应 |
| GET | `/examples/business-error` | 业务异常 |
| GET | `/examples/unexpected-error` | 系统异常 |
| GET | `/examples/validation/query?age=18` | 查询参数校验 |
| POST | `/examples/validation/body` | 请求体校验 |
| POST | `/examples/orders` | 创建订单 |
| GET | `/examples/orders/{id}` | 查询订单 |
| POST | `/examples/orders/{id}/cancel` | 取消订单 |
| POST | `/examples/inventory` | 初始化库存 |
| GET | `/examples/inventory?productId=BOOK-001` | 查询库存 |
| POST | `/examples/inventory/replenish` | 补货 |
| POST | `/examples/checkout/{orderId}` | 结算并扣减库存 |

### 在 dev 体验结算

全程使用同一个新商品编号。将 ORDER_ID 替换为创建订单时 201 响应中的 ID。首次结算返回 409，补货后再次结算成功，库存变为零。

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

### 内存存储限制

业务校验失败时原快照不变，顺序重复结算返回 409。两个内存仓储之间没有原子事务和回滚机制，写入失败可能造成部分更新，并发操作可能丢失更新。生产环境需实现真实事务边界与并发控制。重启后数据清空。

## 测试与构建

| 命令 | 用途 |
| --- | --- |
| `./mvnw clean verify` | 构建、测试、打包和检查格式 |
| `./mvnw test` | 运行单元测试 |
| `./mvnw spotless:apply` | 格式化 Java 源码 |
| `./mvnw spotless:check` | 检查格式 |
| `./mvnw dependency:tree` | 查看依赖树 |

### 单元测试

OrderTest 和 InventoryTest 使用纯 JUnit Jupiter 检查状态流转、数量边界和库存变化，无需启动 Spring。分层依赖和循环依赖由人工审查。

```text
src/test/java/org/example/domain
├── order/OrderTest.java
└── inventory/InventoryTest.java
```

### HTTP 冒烟验证

在 dev 环境执行以下命令，依次检查业务 404、路径 404、405 和 Allow、406、415 和 Accept，以及安全的 500。检查 X-Request-ID，只有最后一个请求应记录 ERROR 堆栈。default 和 prod 下确认 /examples/success 和 /v3/api-docs 返回 404。

```bash
base=http://localhost:8080
curl -i "$base/examples/business-error"
curl -i "$base/missing"
curl -i -X POST "$base/examples/success"
curl -i -H 'Accept: text/plain' "$base/examples/success"
curl -i -H 'Content-Type: text/plain' -d '{}' "$base/examples/orders"
curl -i "$base/examples/unexpected-error"
```

## 工程维护

使用 SLF4J 和 Logback，避免记录敏感信息。Spotless 使用 Google Java Format（AOSP）。Maven Enforcer 要求 JDK 21 和 Maven 3.9.x。

优先使用 Spring Boot BOM，升级时复核手动覆盖的版本。Dependabot 每周检查 Maven 和 GitHub Actions 更新。

详细开发与日志规范见 [AGENTS.md](AGENTS.md)。提交代码或创建 PR 前运行 `./mvnw clean verify`；CI 在 main push、目标为 main 的 PR 及手动触发时执行相同检查。
