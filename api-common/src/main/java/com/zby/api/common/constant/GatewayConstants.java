package com.zby.api.common.constant;

/**
 * 网关与开放平台公共常量
 */
public final class GatewayConstants {

    private GatewayConstants() {
    }

    /**
     * 开放 API 统一路径前缀（与管理面 /api/** 隔离）
     */
    public static final String OPEN_API_PREFIX = "/open/";

    /**
     * 鉴权请求头：调用方 AccessKey
     */
    public static final String HEADER_ACCESS_KEY = "X-Access-Key";

    /**
     * 鉴权请求头：HMAC-SHA256 请求签名
     */
    public static final String HEADER_SIGN = "X-Sign";

    /**
     * Gateway Exchange 上下文属性 Key
     */
    public static final String ATTR_USER_ID = "api.gateway.userId";
    public static final String ATTR_ACCESS_KEY = "api.gateway.accessKey";
    public static final String ATTR_INTERFACE_INFO = "api.gateway.interfaceInfo";
}
