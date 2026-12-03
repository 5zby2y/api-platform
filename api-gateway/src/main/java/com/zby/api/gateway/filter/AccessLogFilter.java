package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.dto.InvokeLogDTO;
import com.zby.api.common.service.InterfaceRpcService;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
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

import java.net.InetSocketAddress;
import java.util.UUID;

/**
 * 全链路追踪与异步调用日志过滤器（最外层洋葱 order = -30）：
 * 为每次请求注入 X-Request-Id，请求结束后异步落库开放 API 调用流水
 */
@Slf4j
@Component
public class AccessLogFilter implements GlobalFilter, Ordered {

    @Setter
    @Autowired(required = false)
    private InterfaceRpcService interfaceRpcService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String incomingReqId = request.getHeaders().getFirst(GatewayConstants.HEADER_REQUEST_ID);
        String requestId = StringUtils.hasText(incomingReqId) ? incomingReqId : UUID.randomUUID().toString().replace("-", "");
        long startTime = System.currentTimeMillis();

        exchange.getAttributes().put(GatewayConstants.ATTR_REQUEST_ID, requestId);
        exchange.getAttributes().put(GatewayConstants.ATTR_START_TIME, startTime);
        exchange.getResponse().getHeaders().set(GatewayConstants.HEADER_REQUEST_ID, requestId);

        ServerHttpRequest mutatedRequest = request.mutate().header(GatewayConstants.HEADER_REQUEST_ID, requestId).build();
        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();
        String path = request.getURI().getPath();

        return chain.filter(mutatedExchange).doFinally(signalType -> {
            if (!path.startsWith(GatewayConstants.OPEN_API_PREFIX) || interfaceRpcService == null) {
                return;
            }
            InvokeLogDTO dto = buildLog(mutatedExchange, requestId, startTime);
            // 异步上报调用日志，绝不阻塞网关响应或影响主链路
            Mono.fromRunnable(() -> {
                try {
                    interfaceRpcService.recordInvokeLog(dto);
                } catch (Exception e) {
                    log.warn("异步记录调用日志失败, requestId={}: {}", requestId, e.getMessage());
                }
            }).subscribeOn(Schedulers.boundedElastic()).subscribe();
        });
    }

    private InvokeLogDTO buildLog(ServerWebExchange exchange, String requestId, long startTime) {
        ServerHttpRequest request = exchange.getRequest();
        InvokeLogDTO dto = new InvokeLogDTO();
        dto.setRequestId(requestId);
        dto.setUserId(exchange.getAttribute(GatewayConstants.ATTR_USER_ID));
        String ak = exchange.getAttribute(GatewayConstants.ATTR_ACCESS_KEY);
        dto.setAccessKey(ak != null ? ak : request.getHeaders().getFirst(GatewayConstants.HEADER_ACCESS_KEY));
        InterfaceInfoDTO info = exchange.getAttribute(GatewayConstants.ATTR_INTERFACE_INFO);
        dto.setInterfaceId(info == null ? null : info.getId());
        dto.setRequestPath(request.getURI().getPath());
        dto.setMethod(request.getMethodValue());
        HttpStatus status = exchange.getResponse().getStatusCode();
        dto.setStatusCode(status == null ? 200 : status.value());
        dto.setCostMs(System.currentTimeMillis() - startTime);
        InetSocketAddress remote = request.getRemoteAddress();
        dto.setClientIp(remote != null && remote.getAddress() != null ? remote.getAddress().getHostAddress() : "unknown");
        return dto;
    }

    @Override
    public int getOrder() {
        return -30;
    }
}
