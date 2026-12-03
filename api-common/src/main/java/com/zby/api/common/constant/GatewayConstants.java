package com.zby.api.common.constant;

/**
 * 网关与开放平台公共常量
 */
public final class GatewayConstants {

    /** 开放 API 与管理面路径前缀 */
    public static final String OPEN_API_PREFIX = "/open/";
    public static final String ADMIN_API_PREFIX = "/api/";

    /** 开放调用面鉴权与追踪请求头 */
    public static final String HEADER_ACCESS_KEY = "X-Access-Key";
    public static final String HEADER_TIMESTAMP = "X-Timestamp";
    public static final String HEADER_NONCE = "X-Nonce";
    public static final String HEADER_SIGN = "X-Sign";
    public static final String HEADER_RATE_LIMIT_REMAINING = "X-RateLimit-Remaining";
    public static final String HEADER_REQUEST_ID = "X-Request-Id";

    /** 管理面 JWT 鉴权与网关透传身份头 */
    public static final String HEADER_AUTHORIZATION = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_ROLE = "X-User-Role";

    /** 用户角色常量 */
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    /** Gateway Exchange 上下文属性 Key */
    public static final String ATTR_USER_ID = "api.gateway.userId";
    public static final String ATTR_ACCESS_KEY = "api.gateway.accessKey";
    public static final String ATTR_INTERFACE_INFO = "api.gateway.interfaceInfo";
    public static final String ATTR_REQUEST_ID = "api.gateway.requestId";
    public static final String ATTR_START_TIME = "api.gateway.startTime";

    /** Redis Key 前缀 */
    public static final String REDIS_NONCE_PREFIX = "api:nonce:";
    public static final String REDIS_RATE_LIMIT_PREFIX = "api:rate:";

    private GatewayConstants() {
    }
}
