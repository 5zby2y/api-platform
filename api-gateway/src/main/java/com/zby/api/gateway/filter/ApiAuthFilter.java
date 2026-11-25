package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.common.utils.SignUtils;
import com.zby.api.gateway.utils.GatewayResponseUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Optional;

/**
 * 开放 API 鉴权过滤器：校验 X-Access-Key 与 HMAC-SHA256 签名（X-Sign）
 */
@Component
public class ApiAuthFilter implements GlobalFilter, Ordered {

    @DubboReference(check = false)
    private UserRpcService userRpcService;

    public void setUserRpcService(UserRpcService userRpcService) {
        this.userRpcService = userRpcService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 仅拦截 /open/** 开放调用面请求，管理面 /api/** 直接放行
        if (!path.startsWith(GatewayConstants.OPEN_API_PREFIX)) {
            return chain.filter(exchange);
        }

        String accessKey = request.getHeaders().getFirst(GatewayConstants.HEADER_ACCESS_KEY);
        String providedSign = request.getHeaders().getFirst(GatewayConstants.HEADER_SIGN);
        if (!StringUtils.hasText(accessKey) || !StringUtils.hasText(providedSign)) {
            return GatewayResponseUtils.writeError(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    "缺少认证请求头 X-Access-Key 或 X-Sign"
            );
        }

        String method = request.getMethodValue();
        String rawQuery = request.getURI().getRawQuery();
        String signContent = SignUtils.buildSignContent(method, path, rawQuery, accessKey);

        // 将阻塞的 Dubbo RPC 调用卸载到 boundedElastic 线程池，避免阻塞 Netty EventLoop
        // 使用 Optional 包装结果，避免 Mono<Void> 结束时误触发 switchIfEmpty
        return Mono.fromCallable(() -> Optional.ofNullable(userRpcService.getUserAuthByAccessKey(accessKey)))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(userAuthOpt -> {
                    if (!userAuthOpt.isPresent()) {
                        return GatewayResponseUtils.writeError(
                                exchange,
                                HttpStatus.UNAUTHORIZED,
                                "无效的 AccessKey 或账号已被禁用"
                        );
                    }
                    UserAuthDTO userAuth = userAuthOpt.get();
                    if (!Integer.valueOf(1).equals(userAuth.getStatus())) {
                        return GatewayResponseUtils.writeError(
                                exchange,
                                HttpStatus.UNAUTHORIZED,
                                "无效的 AccessKey 或账号已被禁用"
                        );
                    }
                    boolean valid = SignUtils.verify(userAuth.getSecretKey(), signContent, providedSign);
                    if (!valid) {
                        return GatewayResponseUtils.writeError(
                                exchange,
                                HttpStatus.UNAUTHORIZED,
                                "请求签名校验失败"
                        );
                    }
                    // 将已认证用户信息放入上下文，供下游过滤器（限流/配额/日志）复用
                    exchange.getAttributes().put(GatewayConstants.ATTR_USER_ID, userAuth.getId());
                    exchange.getAttributes().put(GatewayConstants.ATTR_ACCESS_KEY, userAuth.getAccessKey());
                    return chain.filter(exchange);
                });
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
