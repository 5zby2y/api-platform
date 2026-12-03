# API Platform（微服务 API 开放平台）

基于 **Spring Boot + Spring Cloud Gateway + 双引擎可插拔 RPC（Apache Dubbo / 自研 Netty RPC）+ Nacos + MyBatis-Plus + MySQL + Redis** 构建的微服务 API 开放与托管平台。

## 整体架构

```mermaid
flowchart TB
    Client["外部开发者 (api-client-sdk) / React 控制台"]
    Gateway["api-gateway (HTTP :8080)"]
    RpcSwitch{"api.rpc.type 配置开关 (dubbo | custom)"}
    UserSvc["api-user-service (HTTP :8101 / Dubbo :20881 / CustomRPC :29881)"]
    IfSvc["api-interface-service (HTTP :8102 / Dubbo :20882 / CustomRPC :29882)"]
    Nacos["Nacos 注册中心 (:8848)"]
    MySQL["MySQL api_platform (:3306)"]
    Redis["Redis (:6379)"]

    Client --> Gateway
    Gateway --> RpcSwitch
    RpcSwitch --> UserSvc
    RpcSwitch --> IfSvc
    UserSvc --> Nacos
    IfSvc --> Nacos
    Gateway --> Nacos
    UserSvc --> MySQL
    IfSvc --> MySQL
    Gateway --> Redis
```

## 完整 6 阶段迭代版本（全部已打 Git Tag）

- **`v0.1`**：微服务基础骨架与 Dubbo RPC 契约（`user`、`interface_info`、管理面静态路由）
- **`v0.2`**：网关核心闭环 — AK/SK HMAC-SHA256 签名校验 + 动态路由转发至 `target_url`
- **`v0.3`**：安全加固与流量治理 — 6 要素签名 + `Timestamp` 时间窗 + Redis `Nonce` 防重放 + Redis Lua 分布式限流
- **`v0.4`**：平台业务闭环 — `user_interface_info` 授权配额与原子扣减 + `interface_info` 参数文档扩展与发布判重 + 管理面 JWT 鉴权与归属校验
- **`v0.5`**：开发者生态与可观测 — `JwtUtils` 升级为 `Auth0 java-jwt` + `api-client-sdk` Starter + 后端安全在线调试 `/api/interface/{id}/invoke` + `X-Request-Id` 与异步调用日志 `api_invoke_log`
- **`v0.6`**（当前版本）：自研轻量级 RPC 框架 `api-rpc`（Netty + 20B 自定义二进制协议 + 粘包拆包 + JSON/JDK 序列化 + Nacos 服务发现 + 轮询/随机负载均衡 + 心跳保活 + JDK 动态代理）+ `api.rpc.type=dubbo|custom` 配置化零侵入无缝切换

## 一键切换 Dubbo / 自研 Netty RPC

修改 3 个服务 `application.yml` 中的 `api.rpc.type`（或启动时传入环境变量 `API_RPC_TYPE=custom`）即可零侵入切换底层 RPC 引擎：

```yaml
api:
  rpc:
    type: custom            # dubbo | custom
    serializer: json        # json | jdk
    loadbalance: roundRobin # roundRobin | random
```

- `type: dubbo`：服务注册到 Nacos 的 `providers:...`，走 Dubbo `20881`/`20882` 端口。
- `type: custom`：服务注册到 Nacos 的 `custom-rpc:...`，走自研 `NettyRpcServer` `29881`/`29882` 端口，业务过滤器与控制器代码一行不改。
