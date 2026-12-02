package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.gateway.config.GatewayGovernanceProperties;
import com.zby.api.gateway.utils.GatewayResponseUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * 防重放过滤器（排在 ApiAuthFilter 验签通过之后，避免非法请求污染 Redis）
 */
@Component
public class ReplayProtectFilter implements GlobalFilter, Ordered {

    private final ReactiveStringRedisTemplate redisTemplate;
    private final GatewayGovernanceProperties governanceProperties;

    public ReplayProtectFilter(
            ReactiveStringRedisTemplate redisTemplate,
            GatewayGovernanceProperties governanceProperties) {
        this.redisTemplate = redisTemplate;
        this.governanceProperties = governanceProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        if (!request.getURI().getPath().startsWith(GatewayConstants.OPEN_API_PREFIX)) {
            return chain.filter(exchange);
        }

        String accessKey = request.getHeaders().getFirst(GatewayConstants.HEADER_ACCESS_KEY);
        String nonce = request.getHeaders().getFirst(GatewayConstants.HEADER_NONCE);
        String redisKey = GatewayConstants.REDIS_NONCE_PREFIX + accessKey + ":" + nonce;
        Duration ttl = Duration.ofSeconds(governanceProperties.getReplay().getWindowSeconds());

        // 原子 SETNX + 过期时间：首次返回 true 放行，重复返回 false 拦截重放
        return redisTemplate.opsForValue()
                .setIfAbsent(redisKey, "1", ttl)
                .flatMap(success -> {
                    if (Boolean.TRUE.equals(success)) {
                        return chain.filter(exchange);
                    }
                    return GatewayResponseUtils.writeError(exchange, HttpStatus.FORBIDDEN, "检测到重复请求，已拦截重放攻击");
                });
    }

    @Override
    public int getOrder() {
        return 10;
    }
}
