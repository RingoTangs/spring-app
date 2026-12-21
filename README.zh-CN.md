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

`ErrorCode`、`BusinessException` 和 `CommonError` 保持框架独立。业务错误在 Domain 定义，通过 `getCode()` 和 `getMessage()` 提供错误码和安全的英文描述。通用错误使用 `BusinessException.of(error)`。业务错误由 controller 通过 `WebErrorResponses.of` 显式映射 HTTP 状态。全局处理器对未映射的业务错误类型返回 500 `COMMON_INTERNAL_SERVER_ERROR`。禁止暴露异常原文、校验细节、SQL 或堆栈。

服务端生成 Request ID，通过成功响应及应用处理的错误响应头 `X-Request-ID` 返回，用于关联已有日志；客户端传入的 ID 不被信任。它不是身份凭证。浏览器跨域读取时，需按应用的 CORS 策略暴露该响应头。

详细开发与日志规范见 [AGENTS.md](AGENTS.md)。提交代码或创建 PR 前运行 `./mvnw clean verify`；CI 在 main push、目标为 main 的 PR 及手动触发时执行相同检查。

## 从模板创建项目

1. 仓库已启用模板功能时，使用 GitHub 的 **Use this template**，或将代码复制到新仓库。
2. 修改 `pom.xml` 的项目坐标、`name`、`description`（保留 Boot parent），`src/main/resources/application.yml` 的 `spring.application.name`，以及 `org.example` 包名。同步修改源码和测试包、导入及 `package-info.java`，保持 `Application` 位于合适的组件扫描根包。
3. 按业务需要替换或删除 dev 示例，同步调整相关测试、OpenAPI 断言和 README 内容。
4. 执行 `./mvnw clean verify`，再以目标 Profile 启动检查。本仓库不会自动重命名项目。

数据库、认证授权、缓存、消息队列、审计存储、Docker 部署及分布式追踪由实际业务按需引入，模板未内置这些组件。

## 轻量级分层单体

单个 Maven 模块生成一个可执行 JAR，在单个 JVM 中运行。按层组织代码，采用轻量级 DDD 和洋葱架构。Application 位于扫描根包，生产类直接放在以下六个包中，不创建子包。每个包使用 JSpecify `@NullMarked`。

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

每层允许依赖自身和表中列出的项目包，禁止循环依赖。

| 包 | 职责 | 允许依赖 |
|---|---|---|
| shared | 纯 Java 公共契约和通用错误 | 无 |
| domain | 业务不变量、领域错误和仓储接口 | shared |
| application | 用例编排和事务边界 | domain, shared |
| controller | HTTP 校验、DTO 和业务错误映射 | application, domain, framework, shared |
| infrastructure | 仓储实现和外部适配器 | application, domain, framework, shared |
| framework | 全局 HTTP 错误、请求 ID、日志和 Spring 配置 | shared |

### 新增用例

1. 在 domain 定义业务规则和仓储契约。shared 和 domain 保持独立，不依赖 Spring、HTTP 和数据库。
2. 在 application 编排加载和保存。Spring 通过 OrderRepository 注入 InMemoryOrderRepository。按需使用 `@Service` 和事务注解。简单用例可直接接收参数并返回领域对象。持久化对象与第三方 DTO 放在 infrastructure。
3. 在 controller 校验输入并转换为 HTTP DTO，优先使用内部 public record。仅在跨控制器复用时创建独立 DTO。禁止直接返回实体或从控制器调用仓储及 Mapper。
4. 订单超限抛出 `BusinessException.of(OrderError.QUANTITY_EXCEEDED)`。控制器局部处理器将其映射为 422，其他错误交给 `WebErrorResponses.from`。framework 负责通用错误和安全兜底。
5. 补充单元测试和 HTTP 测试。执行 `./mvnw test -Dtest=ArchitectureTest` 检查生产字节码、依赖矩阵和循环。允许空层。移除示例时，删除两个控制器、订单相关类和对应测试，清理环境、校验和错误码测试中的示例引用及 OpenAPI 断言，保留通用框架检查。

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
