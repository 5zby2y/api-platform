package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.common.utils.SignUtils;
import com.zby.api.gateway.config.GatewayGovernanceProperties;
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

import java.time.Instant;
import java.util.Optional;

/**
 * 开放 API 鉴权过滤器：校验 X-Access-Key、X-Timestamp 时间窗、X-Nonce 与 6 要素 HMAC-SHA256 签名
 */
@Component
public class ApiAuthFilter implements GlobalFilter, Ordered {

    private final GatewayGovernanceProperties governanceProperties;

    @DubboReference(check = false)
    private UserRpcService userRpcService;

    public ApiAuthFilter(GatewayGovernanceProperties governanceProperties) {
        this.governanceProperties = governanceProperties;
    }

    public void setUserRpcService(UserRpcService userRpcService) {
        this.userRpcService = userRpcService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        if (!path.startsWith(GatewayConstants.OPEN_API_PREFIX)) {
            return chain.filter(exchange);
        }

        String accessKey = request.getHeaders().getFirst(GatewayConstants.HEADER_ACCESS_KEY);
        String timestampStr = request.getHeaders().getFirst(GatewayConstants.HEADER_TIMESTAMP);
        String nonce = request.getHeaders().getFirst(GatewayConstants.HEADER_NONCE);
        String providedSign = request.getHeaders().getFirst(GatewayConstants.HEADER_SIGN);
        if (!StringUtils.hasText(accessKey) || !StringUtils.hasText(timestampStr)
                || !StringUtils.hasText(nonce) || !StringUtils.hasText(providedSign)) {
            return GatewayResponseUtils.writeError(
                    exchange, HttpStatus.UNAUTHORIZED, "缺少认证请求头 X-Access-Key / X-Timestamp / X-Nonce / X-Sign");
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(timestampStr);
        } catch (NumberFormatException e) {
            return GatewayResponseUtils.writeError(exchange, HttpStatus.UNAUTHORIZED, "X-Timestamp 必须是合法的 Unix 秒级时间戳");
        }

        long nowSeconds = Instant.now().getEpochSecond();
        long maxDiff = governanceProperties.getReplay().getWindowSeconds();
        if (Math.abs(nowSeconds - timestamp) > maxDiff) {
            return GatewayResponseUtils.writeError(exchange, HttpStatus.UNAUTHORIZED, "请求时间戳已过期或超出允许时间窗");
        }

        String method = request.getMethodValue();
        String rawQuery = request.getURI().getRawQuery();
        String signContent = SignUtils.buildSignContent(method, path, rawQuery, accessKey, timestampStr, nonce);

        return Mono.fromCallable(() -> Optional.ofNullable(userRpcService.getUserAuthByAccessKey(accessKey)))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(userAuthOpt -> {
                    if (!userAuthOpt.isPresent()) {
                        return GatewayResponseUtils.writeError(exchange, HttpStatus.UNAUTHORIZED, "无效的 AccessKey 或账号已被禁用");
                    }
                    UserAuthDTO userAuth = userAuthOpt.get();
                    if (!Integer.valueOf(1).equals(userAuth.getStatus())) {
                        return GatewayResponseUtils.writeError(exchange, HttpStatus.UNAUTHORIZED, "无效的 AccessKey 或账号已被禁用");
                    }
                    if (!SignUtils.verify(userAuth.getSecretKey(), signContent, providedSign)) {
                        return GatewayResponseUtils.writeError(exchange, HttpStatus.UNAUTHORIZED, "请求签名校验失败");
                    }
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
