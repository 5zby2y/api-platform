package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.gateway.utils.GatewayResponseUtils;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.RouteToRequestUrlFilter;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.net.URI;
import java.util.Optional;

/**
 * 开放 API 动态路由过滤器：在 RouteToRequestUrlFilter 之后将 /open/** 动态改写为 targetUrl
 */
@Component
public class DynamicRouteFilter implements GlobalFilter, Ordered {

    @Setter
    @Autowired(required = false)
    private InterfaceRpcService interfaceRpcService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        if (!path.startsWith(GatewayConstants.OPEN_API_PREFIX)) {
            return chain.filter(exchange);
        }

        String method = request.getMethodValue();
        return Mono.fromCallable(() -> Optional.ofNullable(interfaceRpcService.getPublishedInterface(path, method))).subscribeOn(Schedulers.boundedElastic()).flatMap(interfaceInfoOpt -> {
            if (!interfaceInfoOpt.isPresent() || !StringUtils.hasText(interfaceInfoOpt.get().getTargetUrl())) {
                return GatewayResponseUtils.writeError(exchange, HttpStatus.NOT_FOUND, "接口不存在或未发布");
            }
            InterfaceInfoDTO interfaceInfo = interfaceInfoOpt.get();
            URI targetUri = buildTargetUri(interfaceInfo, request);
            exchange.getAttributes().put(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR, targetUri);
            exchange.getAttributes().put(GatewayConstants.ATTR_INTERFACE_INFO, interfaceInfo);
            return chain.filter(exchange);
        });
    }

    private URI buildTargetUri(InterfaceInfoDTO info, ServerHttpRequest request) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(info.getTargetUrl());
        if (!request.getQueryParams().isEmpty()) {
            builder.queryParams(request.getQueryParams());
        }
        return builder.build().encode().toUri();
    }

    @Override
    public int getOrder() {
        return RouteToRequestUrlFilter.ROUTE_TO_URL_FILTER_ORDER + 1;
    }
}
