package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.JwtClaims;
import com.zby.api.common.utils.JwtUtils;
import com.zby.api.gateway.config.GatewayGovernanceProperties;
import com.zby.api.gateway.utils.GatewayResponseUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 管理面 JWT 认证过滤器：
 * 保护 /api/** 后台管理接口，放行登录/注册，验签后将真实用户身份透传给下游微服务
 */
@Component
public class AdminJwtAuthFilter implements GlobalFilter, Ordered {

    private static final Set<String> WHITELIST = new HashSet<>(Arrays.asList(
            "/api/user/register",
            "/api/user/login"
    ));

    private final GatewayGovernanceProperties governanceProperties;

    public AdminJwtAuthFilter(GatewayGovernanceProperties governanceProperties) {
        this.governanceProperties = governanceProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 非 /api/** 管理面请求（如 /open/**）或白名单接口直接放行
        if (!path.startsWith(GatewayConstants.ADMIN_API_PREFIX) || WHITELIST.contains(path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(GatewayConstants.HEADER_AUTHORIZATION);
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith(GatewayConstants.BEARER_PREFIX)) {
            return GatewayResponseUtils.writeError(exchange, HttpStatus.UNAUTHORIZED, "请先登录并携带 Authorization: Bearer <token>");
        }

        String token = authHeader.substring(GatewayConstants.BEARER_PREFIX.length()).trim();
        JwtClaims claims = JwtUtils.verifyAndParse(token, governanceProperties.getJwt().getSecret());
        if (claims == null) {
            return GatewayResponseUtils.writeError(exchange, HttpStatus.UNAUTHORIZED, "登录凭证无效或已过期");
        }

        // 先清除外部客户端可能伪造的身份头，再写入网关验签后的可信身份信息
        ServerHttpRequest mutatedRequest = request.mutate()
                .headers(headers -> {
                    headers.remove(GatewayConstants.HEADER_USER_ID);
                    headers.remove(GatewayConstants.HEADER_USER_ROLE);
                    headers.set(GatewayConstants.HEADER_USER_ID, String.valueOf(claims.getUserId()));
                    headers.set(GatewayConstants.HEADER_USER_ROLE, claims.getRole());
                })
                .build();
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        return -20;
    }
}
