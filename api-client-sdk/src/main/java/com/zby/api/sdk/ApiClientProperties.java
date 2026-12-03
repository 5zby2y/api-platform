package com.zby.api.sdk;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 外部开发者接入配置（application.yml 中配置 api.client.* 即可自动注入 ApiClient）
 */
@Data
@ConfigurationProperties(prefix = "api.client")
public class ApiClientProperties {

    private String gatewayUrl = "http://127.0.0.1:8080";

    private String accessKey;

    private String secretKey;

    private long connectTimeoutMs = 3000;

    private long readTimeoutMs = 5000;
}
