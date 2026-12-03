package com.zby.api.sdk;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring Boot Starter 自动装配：配置 api.client.access-key 与 secret-key 后自动注册 ApiClient Bean
 */
@Configuration
@EnableConfigurationProperties(ApiClientProperties.class)
public class ApiClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "api.client", name = {"access-key", "secret-key"})
    public ApiClient apiClient(ApiClientProperties properties) {
        return new ApiClient(
                properties.getGatewayUrl(),
                properties.getAccessKey(),
                properties.getSecretKey(),
                properties.getConnectTimeoutMs(),
                properties.getReadTimeoutMs()
        );
    }
}
