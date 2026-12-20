# Spring App

[English](README.md) | 简体中文

轻量级 Spring Boot REST API 开发模板，提供常见后端基础能力，不预先绑定数据库、认证授权或部署架构。

**技术栈：** Java 21 · Spring Boot 4.1.1 · Maven Wrapper 3.9.15

## 核心能力

- Spring MVC 与 Jakarta Validation，支持 HTTP API 和请求参数校验。
- BusinessException 提供稳定错误码和默认英文消息。
- 仅开发环境启用的 Swagger UI 和 OpenAPI 文档。
- SLF4J + Logback、生产 JSON 控制台日志及 Request ID 日志关联。
- JUnit、MockMvc、Spotless 和 GitHub Actions CI。

## 快速开始

安装 JDK 21。项目提供的 Wrapper 会下载 Maven，无需单独安装 Maven。

```bash
./mvnw clean verify
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

默认端口为 **8080**。启用 dev 后可访问：

- Swagger UI：<http://localhost:8080/swagger-ui.html>
- OpenAPI：<http://localhost:8080/v3/api-docs>
- 示例接口：<http://localhost:8080/examples/success>

Windows 使用 `mvnw.cmd` 替代 `./mvnw`，PowerShell 使用 `.\mvnw.cmd`。

## 环境配置

| Profile | Swagger / 示例接口 | 控制台日志 |
|---|---|---|
| 默认 | 关闭 | 文本 |
| dev | 开启 | 文本 |
| prod | 关闭 | JSON |

`ExampleController` 和 Swagger 仅在 dev 启用。生产环境禁止激活 dev，包括同时使用 dev 和 prod。生产日志采用 Logstash JSON 格式并输出至控制台，默认不创建日志文件。

## API 约定

统一错误响应仅包含 `code` 和 `message`：

```json
{
  "code": "COMMON_NOT_FOUND",
  "message": "Resource not found"
}
```

客户端依据稳定的 `code` 进行业务判断并自行实现国际化。`message` 是供人阅读的默认英文描述，不作为判断依据。`Accept-Language` 和 JVM Locale 均不改变响应。邮件、通知和报表等业务场景可按需引入国际化。

`ErrorCode`、`BusinessException` 和 `CommonError` 保持框架独立。模块错误在 Domain 定义，通过 `getCode()` 和 `getMessage()` 提供错误码和安全的英文描述。通用错误使用 `BusinessException.of(error)`。模块异常由 Interfaces 通过 `WebErrorResponses.of` 显式映射 HTTP 状态。全局处理器对未映射的业务错误类型返回 500 `COMMON_INTERNAL_SERVER_ERROR`。禁止暴露异常原文、校验细节、SQL 或堆栈。

服务端生成 Request ID，通过成功响应及应用处理的错误响应头 `X-Request-ID` 返回，用于关联已有日志；客户端传入的 ID 不被信任。它不是身份凭证。浏览器跨域读取时，需按应用的 CORS 策略暴露该响应头。

详细开发与日志规范见 [AGENTS.md](AGENTS.md)。提交代码或创建 PR 前运行 `./mvnw clean verify`；CI 在 main push、目标为 main 的 PR 及手动触发时执行相同检查。

## 从模板创建项目

1. 仓库已启用模板功能时，使用 GitHub 的 **Use this template**，或将代码复制到新仓库。
2. 修改 `pom.xml` 的项目坐标、`name`、`description`（保留 Boot parent），`src/main/resources/application.yml` 的 `spring.application.name`，以及 `org.example` 包名。同步修改源码和测试包、导入及 `package-info.java`，保持 `Application` 位于合适的组件扫描根包。
3. 按业务需要替换或删除 dev 示例，同步调整相关测试、OpenAPI 断言和 README 内容。
4. 执行 `./mvnw clean verify`，再以目标 Profile 启动检查。本仓库不会自动重命名项目。

数据库、认证授权、缓存、消息队列、审计存储、Docker 部署及分布式追踪由实际业务按需引入，模板未内置这些组件。

## 模块化单体

一个 Maven 模块生成一个可执行 JAR，在单个 JVM 中运行。按业务功能组织代码，让同一业务能力的修改集中在一个模块内。仅在 dev 启用的 Web 示例演示 HTTP 规范，order 演示洋葱架构。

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

业务模块可依赖纯 Java 共享内核。禁止 kernel 依赖 infrastructure、shared 依赖业务模块，以及其他包依赖 Web demo。ArchUnit 同时检查包内外的依赖方向和包间、模块间的循环。类直接放在所属层，职责需要进一步分组时再建子包。迁移自早期版本时，请按上图更新 Java 导入和日志类别过滤条件。

### 新增业务模块

1. 在启动类根包下新增 `modules.<feature>`，按需建包。每个生产包使用 JSpecify `@NullMarked`。
2. 在纯 Java 领域对象中维护不变量。由 Domain 定义仓储接口，让业务需求决定存储契约。领域层禁止依赖 HTTP、Spring、SQL、ORM 、`RequestError` 和 `ErrorResponse`。
3. Application 编排用例，注入领域仓储或应用端口。按需使用 Spring 服务注解和应用层事务。Infrastructure 实现端口并转换持久化对象。
4. Interfaces 校验请求，调用应用服务并转换响应 DTO。参照 `OrderExceptionHandler` 在此将领域异常映射为 HTTP 状态和默认英文响应。通用 Web 组件归入 `shared.infrastructure.web`，仅将真正共用的纯领域概念放入 `shared.kernel`。
5. 跨模块契约和事件载荷只通过所属模块的 `api` 包公开，契约由 Application 实现。禁止访问其他模块内部或形成循环。普通 Spring 事件本身不保证持久投递或在事务提交后处理。
6. 补充领域、应用服务、适配器和 HTTP 测试。执行 `./mvnw test -Dtest=ArchitectureTest` 检查生产字节码依赖和违规测试夹具。test 和 verify 都会执行这些检查。删除所有示例时，先添加首个业务模块以满足生产模块存在性断言。

源码依赖从 Interfaces 经 Application 指向 Domain，Infrastructure 依赖 Domain 或应用端口。运行时 Spring 通过 OrderRepository 接口将 InMemoryOrderRepository 注入 OrderApplicationService。

仅测试阶段依赖 ArchUnit，检查分层、共享组件依赖、公开 API 边界和循环。需要模块集成测试、自动生成文档或持久化事件发布时，再评估与 Boot 4.1 对应的 Spring Modulith 2.1。其默认发现启动根包的直接子包，需要适配嵌套模块并声明命名接口，届时合并重复检查。

### 体验订单示例

以 dev 启动，示例 Bean 仅在该环境注册。数据保存在内存中，重启清空。查询时替换为 201 响应中的 ID，或使用 Location 地址。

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
