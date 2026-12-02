package com.zby.api.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 网关安全治理配置（防重放时间窗与限流阈值）
 */
@Data
@Component
@ConfigurationProperties(prefix = "api.gateway")
public class GatewayGovernanceProperties {

    private Replay replay = new Replay();

    private RateLimit rateLimit = new RateLimit();

    @Data
    public static class Replay {
        /** 允许的客户端时间偏移窗口及 Nonce 缓存时长（秒），默认 5 分钟 */
        private long windowSeconds = 300;
    }

    @Data
    public static class RateLimit {
        /** 限流统计窗口（秒），默认 1 秒 */
        private long windowSeconds = 1;
        /** 单窗口内允许的最大请求数（单 AK + 单接口维度），默认 5 */
        private long maxRequests = 5;
    }
}
