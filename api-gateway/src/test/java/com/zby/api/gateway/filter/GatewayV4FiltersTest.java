package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.common.utils.JwtUtils;
import com.zby.api.gateway.config.GatewayGovernanceProperties;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GatewayV4FiltersTest {

    @Test
    void testAdminJwtFilterWhitelistAndAuthAndAntiSpoofing() {
        GatewayGovernanceProperties props = new GatewayGovernanceProperties();
        AdminJwtAuthFilter filter = new AdminJwtAuthFilter(props);

        // 1. 登录白名单直接放行
        MockServerWebExchange loginExchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/user/login").build());
        AtomicReference<String> passedUser = new AtomicReference<>("none");
        filter.filter(loginExchange, ex -> {
            passedUser.set("ok");
            return Mono.empty();
        }).block();
        assertEquals("ok", passedUser.get());

        // 2. 管理接口无 Token 被拦 401
        MockServerWebExchange noTokenExchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/interface/list").build());
        filter.filter(noTokenExchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.UNAUTHORIZED, noTokenExchange.getResponse().getStatusCode());

        // 3. 合法 Token 放行，并覆盖外部伪造的 X-User-Id / X-User-Role
        String token = JwtUtils.generateToken(7L, "alice", "USER", props.getJwt().getSecret(), 3600);
        MockServerWebExchange validExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/interface/list")
                        .header(GatewayConstants.HEADER_AUTHORIZATION, "Bearer " + token)
                        .header(GatewayConstants.HEADER_USER_ID, "999")
                        .header(GatewayConstants.HEADER_USER_ROLE, "ADMIN")
                        .build()
        );
        AtomicReference<String> forwardedId = new AtomicReference<>();
        AtomicReference<String> forwardedRole = new AtomicReference<>();
        filter.filter(validExchange, ex -> {
            forwardedId.set(ex.getRequest().getHeaders().getFirst(GatewayConstants.HEADER_USER_ID));
            forwardedRole.set(ex.getRequest().getHeaders().getFirst(GatewayConstants.HEADER_USER_ROLE));
            return Mono.empty();
        }).block();
        assertEquals("7", forwardedId.get());
        assertEquals("USER", forwardedRole.get());
    }

    @Test
    void testQuotaFilterBlocksWhenNoQuotaAndDeductsOnSuccess() {
        QuotaFilter filter = new QuotaFilter();
        InterfaceRpcService interfaceRpcService = Mockito.mock(InterfaceRpcService.class);
        filter.setInterfaceRpcService(interfaceRpcService);

        InterfaceInfoDTO info = new InterfaceInfoDTO();
        info.setId(11L);

        // 1. 余量为 0 拦截返回 403，且不调用扣减
        when(interfaceRpcService.hasQuota(100L, 11L)).thenReturn(false);
        MockServerWebExchange denied = MockServerWebExchange.from(MockServerHttpRequest.get("/open/hello").build());
        denied.getAttributes().put(GatewayConstants.ATTR_USER_ID, 100L);
        denied.getAttributes().put(GatewayConstants.ATTR_INTERFACE_INFO, info);
        filter.filter(denied, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.FORBIDDEN, denied.getResponse().getStatusCode());
        verify(interfaceRpcService, never()).deductQuota(anyLong(), anyLong());

        // 2. 有余量且上游返回 200，触发一次原子扣次
        when(interfaceRpcService.hasQuota(100L, 11L)).thenReturn(true);
        when(interfaceRpcService.deductQuota(100L, 11L)).thenReturn(true);
        MockServerWebExchange ok = MockServerWebExchange.from(MockServerHttpRequest.get("/open/hello").build());
        ok.getAttributes().put(GatewayConstants.ATTR_USER_ID, 100L);
        ok.getAttributes().put(GatewayConstants.ATTR_INTERFACE_INFO, info);
        filter.filter(ok, ex -> {
            ex.getResponse().setStatusCode(HttpStatus.OK);
            return Mono.empty();
        }).block();
        verify(interfaceRpcService, times(1)).deductQuota(100L, 11L);
    }
}
