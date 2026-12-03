# API Platform（微服务 API 开放平台）

基于 **Spring Boot + Spring Cloud Gateway + Apache Dubbo + Nacos + MyBatis-Plus + MySQL + Redis** 构建的微服务 API 开放与托管平台。

## 整体架构

```mermaid
flowchart TB
    Client["外部开发者 (api-client-sdk) / 平台前端"]
    Gateway["api-gateway (HTTP :8080)"]
    UserSvc["api-user-service (HTTP :8101 / Dubbo :20881)"]
    IfSvc["api-interface-service (HTTP :8102 / Dubbo :20882)"]
    Common["api-common (RPC 契约 / DTO / Auth0 JWT & Sign 工具)"]
    Nacos["Nacos 注册中心 (:8848)"]
    MySQL["MySQL api_platform (:3306)"]
    Redis["Redis (:6379)"]

    Client --> Gateway
    Gateway --> UserSvc
    Gateway --> IfSvc
    IfSvc -->|"在线调试复用 SDK 调网关"| Gateway
    UserSvc --> Nacos
    IfSvc --> Nacos
    Gateway --> Nacos
    UserSvc --> MySQL
    IfSvc --> MySQL
    Gateway --> Redis
```

## 分阶段迭代路线（按 Git Tag 学习）

- **`v0.1`**：微服务基础骨架与 Dubbo RPC 契约（`user`、`interface_info`、管理面静态路由）
- **`v0.2`**：网关核心闭环 — AK/SK HMAC-SHA256 签名校验 + 动态路由转发至 `target_url`
- **`v0.3`**：安全加固与流量治理 — 6 要素签名 + `Timestamp` 时间窗 + Redis `Nonce` 防重放 + Redis Lua 分布式限流
- **`v0.4`**：平台业务闭环 — `user_interface_info` 授权配额与原子扣减 + `interface_info` 参数文档扩展与发布判重 + 管理面 JWT 鉴权与归属校验
- **`v0.5`**（当前版本）：开发者生态与可观测 — `JwtUtils` 升级为 `Auth0 java-jwt` + `api-client-sdk` Starter + 后端安全在线调试 `/api/interface/{id}/invoke` + `X-Request-Id` 与异步调用日志 `api_invoke_log`
- **`v0.6`**：自研轻量级 RPC 框架（Netty + 自定义协议 + Nacos）+ `api.rpc.type=dubbo|custom` 配置化无缝切换

## v0.5 快速体验

1. **数据库升级**：老库执行 `sql/migration_v0.5.sql` 新增 `api_invoke_log` 表。
2. **使用 `api-client-sdk`**：外部 Spring Boot 项目引入 `com.zby:api-client-sdk`，配置 `api.client.access-key` / `secret-key` 即可直接注入 `ApiClient` 一行代码调用开放接口。
3. **安全在线调试**：登录拿 JWT 后调 `POST /api/interface/{id}/invoke`，后端通过 Dubbo 获取登录用户 AK/SK 并复用 `ApiClient` 调网关，浏览器全程不接触 `SecretKey`。
4. **查看调用日志**：调用 `/open/**` 后响应头会自动带上 `X-Request-Id`，可通过 `GET /api/interface/logs/my`（管理员可调 `/all`）查看耗时与状态流水。
