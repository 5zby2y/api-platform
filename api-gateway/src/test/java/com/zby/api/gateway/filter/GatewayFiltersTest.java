package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.common.utils.SignUtils;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GatewayFiltersTest {

    @Test
    void testAuthFilterPassesManagementPath() {
        ApiAuthFilter filter = new ApiAuthFilter();
        UserRpcService userRpcService = Mockito.mock(UserRpcService.class);
        filter.setUserRpcService(userRpcService);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/user/login").build()
        );
        AtomicBoolean passed = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            passed.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertTrue(passed.get());
        verifyNoInteractions(userRpcService);
    }

    @Test
    void testAuthFilterRejectsMissingHeaders() {
        ApiAuthFilter filter = new ApiAuthFilter();
        filter.setUserRpcService(Mockito.mock(UserRpcService.class));

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello").build()
        );
        GatewayFilterChain chain = ex -> Mono.empty();

        filter.filter(exchange, chain).block();
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void testAuthFilterValidatesSignatureAndSetsAttributes() {
        ApiAuthFilter filter = new ApiAuthFilter();
        UserRpcService userRpcService = Mockito.mock(UserRpcService.class);
        filter.setUserRpcService(userRpcService);

        UserAuthDTO auth = new UserAuthDTO();
        auth.setId(100L);
        auth.setUsername("alice");
        auth.setAccessKey("ak_demo");
        auth.setSecretKey("sk_demo");
        auth.setStatus(1);
        when(userRpcService.getUserAuthByAccessKey("ak_demo")).thenReturn(auth);

        String signContent = SignUtils.buildSignContent("GET", "/open/hello", "name=zby", "ak_demo");
        String sign = SignUtils.sign("sk_demo", signContent);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello?name=zby")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_demo")
                        .header(GatewayConstants.HEADER_SIGN, sign)
                        .build()
        );

        AtomicBoolean passed = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            passed.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertTrue(passed.get());
        assertNull(exchange.getResponse().getStatusCode());
        assertEquals(Long.valueOf(100L), exchange.getAttribute(GatewayConstants.ATTR_USER_ID));
        assertEquals("ak_demo", exchange.getAttribute(GatewayConstants.ATTR_ACCESS_KEY));
    }

    @Test
    void testAuthFilterRejectsUnknownAccessKeyAndInvalidSign() {
        ApiAuthFilter filter = new ApiAuthFilter();
        UserRpcService userRpcService = Mockito.mock(UserRpcService.class);
        filter.setUserRpcService(userRpcService);

        when(userRpcService.getUserAuthByAccessKey("ak_unknown")).thenReturn(null);
        MockServerWebExchange unknownExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_unknown")
                        .header(GatewayConstants.HEADER_SIGN, "fake_sign")
                        .build()
        );
        filter.filter(unknownExchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.UNAUTHORIZED, unknownExchange.getResponse().getStatusCode());

        UserAuthDTO auth = new UserAuthDTO();
        auth.setId(100L);
        auth.setAccessKey("ak_demo");
        auth.setSecretKey("sk_demo");
        auth.setStatus(1);
        when(userRpcService.getUserAuthByAccessKey("ak_demo")).thenReturn(auth);

        MockServerWebExchange badSignExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello?name=zby")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_demo")
                        .header(GatewayConstants.HEADER_SIGN, "bad_sign")
                        .build()
        );
        filter.filter(badSignExchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.UNAUTHORIZED, badSignExchange.getResponse().getStatusCode());
    }

    @Test
    void testDynamicRouteFilterRewritesTargetUriWithQueryParams() {
        DynamicRouteFilter filter = new DynamicRouteFilter();
        InterfaceRpcService interfaceRpcService = Mockito.mock(InterfaceRpcService.class);
        filter.setInterfaceRpcService(interfaceRpcService);

        InterfaceInfoDTO info = new InterfaceInfoDTO();
        info.setId(1L);
        info.setName("hello");
        info.setRequestPath("/open/hello");
        info.setTargetUrl("http://127.0.0.1:8101/demo/hello");
        info.setMethod("GET");
        info.setStatus(1);
        when(interfaceRpcService.getPublishedInterface("/open/hello", "GET")).thenReturn(info);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello?name=zby").build()
        );
        AtomicBoolean passed = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            passed.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertTrue(passed.get());
        assertNull(exchange.getResponse().getStatusCode());

        URI targetUri = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
        assertEquals(URI.create("http://127.0.0.1:8101/demo/hello?name=zby"), targetUri);
        assertEquals(info, exchange.getAttribute(GatewayConstants.ATTR_INTERFACE_INFO));
    }

    @Test
    void testDynamicRouteFilterReturns404WhenNotPublished() {
        DynamicRouteFilter filter = new DynamicRouteFilter();
        InterfaceRpcService interfaceRpcService = Mockito.mock(InterfaceRpcService.class);
        filter.setInterfaceRpcService(interfaceRpcService);
        when(interfaceRpcService.getPublishedInterface("/open/unknown", "GET")).thenReturn(null);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/unknown").build()
        );

        filter.filter(exchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.NOT_FOUND, exchange.getResponse().getStatusCode());
    }
}
