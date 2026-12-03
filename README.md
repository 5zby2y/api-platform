# API Platform（微服务 API 开放平台）

基于 **Spring Boot + Spring Cloud Gateway + Apache Dubbo + Nacos + MyBatis-Plus + MySQL + Redis** 构建的微服务 API 开放与托管平台。

## 整体架构

```mermaid
flowchart TB
    Client["外部调用方 / 平台前端"]
    Gateway["api-gateway (HTTP :8080)"]
    UserSvc["api-user-service (HTTP :8101 / Dubbo :20881)"]
    IfSvc["api-interface-service (HTTP :8102 / Dubbo :20882)"]
    Common["api-common (RPC 契约 / DTO / JWT & Sign 工具)"]
    Nacos["Nacos 注册中心 (:8848)"]
    MySQL["MySQL api_platform (:3306)"]
    Redis["Redis (:6379)"]

    Client --> Gateway
    Gateway --> UserSvc
    Gateway --> IfSvc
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
- **`v0.4`**（当前版本）：平台业务闭环 — `user_interface_info` 授权配额与原子扣减 + `interface_info` 参数文档扩展与发布判重 + 管理面 JWT 鉴权与归属校验
- **`v0.5`**：开发者生态与可观测 — `api-client-sdk` Spring Boot Starter + 平台在线调试接口 + `X-Request-Id` 异步调用日志 + `JwtUtils` 升级为 `Auth0 java-jwt`
- **`v0.6`**：自研轻量级 RPC 框架（Netty + 自定义协议 + Nacos）+ `api.rpc.type=dubbo|custom` 配置化无缝切换

## v0.4 完整联调步骤

1. **数据库升级**：新库执行 `sql/init.sql`；已有 v0.1~v0.3 老库直接执行 `sql/migration_v0.4.sql`。
2. **注册并登录拿 JWT**：
   - `POST http://127.0.0.1:8080/api/user/register`
   - `POST http://127.0.0.1:8080/api/user/login` → 响应里拿到 `token`
3. **带 JWT 操作管理接口**（Header 加 `Authorization: Bearer <token>`）：
   - `GET /api/user/keys` 查看本人的 `accessKey` 和 `secretKey`
   - `POST /api/interface/add` 新增接口（支持填写 `requestParams` / `responseParams` JSON 文档），再调用 `POST /api/interface/{id}/publish` 发布（同路径+方法自动判重）
   - `POST /api/interface/quota/grant`（如 `{"interfaceId": 1, "addNum": 10}`）开通接口并充值 10 次调用配额
4. **带 6 要素签名调 `/open/hello?name=zby`**：
   - 正常调用返回 `Hello, zby`，并自动原子扣减 1 次配额（`GET /api/interface/quota/my` 可查剩余次数）；
   - 未开通或余量归零时网关直接拦截返回 `403 未开通该接口或剩余调用次数不足`。
