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
- **`v0.3`**（当前版本）：安全加固与流量治理 — 6 要素签名 + `Timestamp` 时间窗 + Redis `Nonce` 防重放 + Redis Lua 分布式限流
- **`v0.4`**：平台业务闭环 — `user_interface_info` 授权配额与原子扣减 + `interface_info` 参数文档扩展与发布判重 + 管理面 JWT 鉴权与归属校验
- **`v0.5`**：开发者生态与可观测 — `api-client-sdk` Spring Boot Starter + 平台在线调试接口 + `X-Request-Id` 异步调用日志
- **`v0.6`**：自研轻量级 RPC 框架（Netty + 自定义协议 + Nacos）+ `api.rpc.type=dubbo|custom` 配置化无缝切换

## v0.3 开放接口调用示例（PowerShell）

前置条件：启动 MySQL、Nacos、Redis（`127.0.0.1:6379`）以及 3 个微服务，并已注册用户、发布 `/open/hello`。

```powershell
$ak = "换成你的ak_xxx"
$sk = "换成你的sk_xxx"
$ts = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds().ToString()
$nonce = [Guid]::NewGuid().ToString("N")

# 6 要素待签名串: METHOD\nPATH\nQUERY\nACCESS_KEY\nTIMESTAMP\nNONCE
$content = "GET`n/open/hello`nname=zby`n$ak`n$ts`n$nonce"
$hmac = New-Object System.Security.Cryptography.HMACSHA256([Text.Encoding]::UTF8.GetBytes($sk))
$sign = -join ($hmac.ComputeHash([Text.Encoding]::UTF8.GetBytes($content)) | ForEach-Object { $_.ToString("x2") })

Invoke-RestMethod -Uri "http://127.0.0.1:8080/open/hello?name=zby" -Headers @{
    "X-Access-Key" = $ak
    "X-Timestamp"  = $ts
    "X-Nonce"      = $nonce
    "X-Sign"       = $sign
}
```
- 同样的 `$ts` 和 `$nonce` 重发第二次 → 返回 `403 检测到重复请求，已拦截重放攻击`。
- 1 秒内用不同 `$nonce` 连发超过 5 次 → 返回 `429 请求过于频繁，请稍后再试`。
