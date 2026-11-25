# API Platform（微服务 API 开放平台）

基于 **Spring Boot + Spring Cloud Gateway + Apache Dubbo + Nacos + MyBatis-Plus + MySQL + Redis** 构建的微服务 API 开放与托管平台。

## 整体架构

```mermaid
flowchart TB
    Client["外部调用方 / 平台前端"]
    Gateway["api-gateway (HTTP :8080)"]
    UserSvc["api-user-service (HTTP :8101 / Dubbo :20881)"]
    IfSvc["api-interface-service (HTTP :8102 / Dubbo :20882)"]
    Common["api-common (RPC 契约 / DTO / 公共工具)"]
    Nacos["Nacos 注册中心 (:8848)"]
    MySQL["MySQL api_platform (:3306)"]
    Redis["Redis"]

    Client --> Gateway
    Gateway --> UserSvc
    Gateway --> IfSvc
    UserSvc --> Nacos
    IfSvc --> Nacos
    Gateway --> Nacos
    UserSvc --> MySQL
    IfSvc --> MySQL
    Gateway -.-> Redis
```

## 模块说明

| 模块 | 端口 | 职责 |
| :--- | :--- | :--- |
| `api-common` | - | 跨服务 Dubbo RPC 接口、DTO、统一返回体及公共工具 |
| `api-user-service` | HTTP `8101` / Dubbo `20881` | 用户注册/登录、AK/SK 签发、`UserRpcService`、示例目标接口 `/demo/hello` |
| `api-interface-service` | HTTP `8102` / Dubbo `20882` | 接口元数据管理、草稿/发布状态切换、`InterfaceRpcService` |
| `api-gateway` | HTTP `8080` | 统一流量入口，负责管理面转发与开放接口鉴权、路由、限流等治理 |
| `sql/init.sql` | - | 数据库初始化脚本 |

## 分阶段迭代路线（按 Git Tag 学习）

可以通过 `git checkout <tag>` 或在 GitHub Compare 中对比相邻版本 Diff 进行循序渐进的学习：

- **`v0.1`**：微服务基础骨架与 Dubbo RPC 契约
- **`v0.2`**（当前版本）：网关核心闭环 — AK/SK HMAC-SHA256 签名校验 + 动态路由转发至 `target_url`
- **`v0.3`**：安全加固与流量治理 — `Timestamp` + Redis `Nonce` 防重放 & Redis Lua 分布式限流
- **`v0.4`**：平台业务闭环 — 接口授权与配额扣减（`user_interface_info`）+ 管理面 JWT 鉴权
- **`v0.5`**：开发者生态与可观测 — `api-client-sdk` Spring Boot Starter + `X-Request-Id` 异步调用日志
- **`v0.6`**：自研轻量级 RPC 框架（Netty + 自定义协议 + Nacos）+ 配置化无缝切换 Dubbo / 自研 RPC

## v0.2 开放接口调用说明

1. 注册用户 `POST http://127.0.0.1:8080/api/user/register`，在数据库中获取生成的 `access_key` 和 `secret_key`。
2. 添加并发布接口：
   - `POST http://127.0.0.1:8080/api/interface/add`，配置 `requestPath: "/open/hello"`、`targetUrl: "http://127.0.0.1:8101/demo/hello"`、`method: "GET"`。
   - `POST http://127.0.0.1:8080/api/interface/{id}/publish` 发布上线。
3. 构造待签名串 `METHOD\nPATH\nQUERY\nACCESS_KEY`，使用 `secret_key` 计算 HMAC-SHA256 十六进制小写签名，携带请求头调用：
   - `X-Access-Key`: 你的 `access_key`
   - `X-Sign`: 计算得到的签名
   - 请求 `GET http://127.0.0.1:8080/open/hello?name=zby`，网关验签通过后将自动转发到 `http://127.0.0.1:8101/demo/hello?name=zby`。

## 本地启动前准备

1. 启动 **MySQL**，执行 `sql/init.sql` 初始化 `api_platform` 数据库。
2. 启动 **Nacos**（默认 `127.0.0.1:8848`）。
3. 依次启动 `api-user-service` → `api-interface-service` → `api-gateway`。
