package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.gateway.config.GatewayGovernanceProperties;
import com.zby.api.gateway.utils.GatewayResponseUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.Collections;

/**
 * 分布式限流过滤器：基于 Redis + Lua 脚本按「AK + Method + Path」维度限流
 */
@Component
public class RateLimitFilter implements GlobalFilter, Ordered {

    private final ReactiveStringRedisTemplate redisTemplate;
    private final GatewayGovernanceProperties governanceProperties;
    private final DefaultRedisScript<Long> rateLimitScript;

    public RateLimitFilter(
            ReactiveStringRedisTemplate redisTemplate,
            GatewayGovernanceProperties governanceProperties) {
        this.redisTemplate = redisTemplate;
        this.governanceProperties = governanceProperties;
        this.rateLimitScript = new DefaultRedisScript<>();
        this.rateLimitScript.setLocation(new ClassPathResource("lua/rate_limit.lua"));
        this.rateLimitScript.setResultType(Long.class);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        if (!path.startsWith(GatewayConstants.OPEN_API_PREFIX)) {
            return chain.filter(exchange);
        }

        String accessKey = request.getHeaders().getFirst(GatewayConstants.HEADER_ACCESS_KEY);
        String method = request.getMethodValue().toUpperCase();
        String redisKey = GatewayConstants.REDIS_RATE_LIMIT_PREFIX + accessKey + ":" + method + ":" + path;

        String windowSeconds = String.valueOf(governanceProperties.getRateLimit().getWindowSeconds());
        String maxRequests = String.valueOf(governanceProperties.getRateLimit().getMaxRequests());

        return redisTemplate.execute(rateLimitScript, Collections.singletonList(redisKey), Arrays.asList(windowSeconds, maxRequests))
                .next()
                .flatMap(remaining -> {
                    if (remaining < 0) {
                        return GatewayResponseUtils.writeError(exchange, HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后再试");
                    }
                    exchange.getResponse().getHeaders().set(GatewayConstants.HEADER_RATE_LIMIT_REMAINING, String.valueOf(remaining));
                    return chain.filter(exchange);
                });
    }

    @Override
    public int getOrder() {
        return 20;
    }
}
