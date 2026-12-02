package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.gateway.utils.GatewayResponseUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.RouteToRequestUrlFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * 开放 API 配额校验与扣减过滤器：
 * 紧跟 DynamicRouteFilter(10001) 之后执行；转发前检查配额，上游 2xx 成功返回后原子扣减 1 次
 */
@Component
public class QuotaFilter implements GlobalFilter, Ordered {

    @DubboReference(check = false)
    private InterfaceRpcService interfaceRpcService;

    public void setInterfaceRpcService(InterfaceRpcService interfaceRpcService) {
        this.interfaceRpcService = interfaceRpcService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (!path.startsWith(GatewayConstants.OPEN_API_PREFIX)) {
            return chain.filter(exchange);
        }

        Long userId = exchange.getAttribute(GatewayConstants.ATTR_USER_ID);
        InterfaceInfoDTO interfaceInfo = exchange.getAttribute(GatewayConstants.ATTR_INTERFACE_INFO);
        if (userId == null || interfaceInfo == null) {
            return GatewayResponseUtils.writeError(exchange, HttpStatus.FORBIDDEN, "缺少调用上下文，无法校验接口配额");
        }

        return Mono.fromCallable(() -> interfaceRpcService.hasQuota(userId, interfaceInfo.getId()))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(hasQuota -> {
                    if (!Boolean.TRUE.equals(hasQuota)) {
                        return GatewayResponseUtils.writeError(exchange, HttpStatus.FORBIDDEN, "未开通该接口或剩余调用次数不足");
                    }
                    // 转发上游；仅在上游返回 2xx 成功响应后原子扣减 1 次配额
                    return chain.filter(exchange).then(Mono.defer(() -> {
                        HttpStatus statusCode = exchange.getResponse().getStatusCode();
                        if (statusCode != null && statusCode.is2xxSuccessful()) {
                            return Mono.fromCallable(() -> interfaceRpcService.deductQuota(userId, interfaceInfo.getId()))
                                    .subscribeOn(Schedulers.boundedElastic())
                                    .then();
                        }
                        return Mono.empty();
                    }));
                });
    }

    @Override
    public int getOrder() {
        return RouteToRequestUrlFilter.ROUTE_TO_URL_FILTER_ORDER + 2;
    }
}
