package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.common.utils.SignUtils;
import com.zby.api.gateway.config.GatewayGovernanceProperties;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GatewayV3FiltersTest {

    @Test
    void testAuthFilterValidatesTimestampAndSixFactorSign() {
        GatewayGovernanceProperties props = new GatewayGovernanceProperties();
        ApiAuthFilter filter = new ApiAuthFilter(props);
        UserRpcService userRpcService = Mockito.mock(UserRpcService.class);
        filter.setUserRpcService(userRpcService);

        UserAuthDTO auth = new UserAuthDTO();
        auth.setId(100L);
        auth.setAccessKey("ak_demo");
        auth.setSecretKey("sk_demo");
        auth.setStatus(1);
        when(userRpcService.getUserAuthByAccessKey("ak_demo")).thenReturn(auth);

        String ts = String.valueOf(Instant.now().getEpochSecond());
        String nonce = "n-1001";
        String content = SignUtils.buildSignContent("GET", "/open/hello", "name=zby", "ak_demo", ts, nonce);
        String sign = SignUtils.sign("sk_demo", content);

        MockServerWebExchange okExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello?name=zby")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_demo")
                        .header(GatewayConstants.HEADER_TIMESTAMP, ts)
                        .header(GatewayConstants.HEADER_NONCE, nonce)
                        .header(GatewayConstants.HEADER_SIGN, sign)
                        .build()
        );
        AtomicBoolean passed = new AtomicBoolean(false);
        filter.filter(okExchange, ex -> {
            passed.set(true);
            return Mono.empty();
        }).block();
        assertTrue(passed.get());
        assertNull(okExchange.getResponse().getStatusCode());

        // 测试过期时间戳直接被拦
        String expiredTs = String.valueOf(Instant.now().getEpochSecond() - 600);
        MockServerWebExchange expiredExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello?name=zby")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_demo")
                        .header(GatewayConstants.HEADER_TIMESTAMP, expiredTs)
                        .header(GatewayConstants.HEADER_NONCE, nonce)
                        .header(GatewayConstants.HEADER_SIGN, sign)
                        .build()
        );
        filter.filter(expiredExchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.UNAUTHORIZED, expiredExchange.getResponse().getStatusCode());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testReplayProtectFilterAllowsFirstAndBlocksDuplicate() {
        ReactiveStringRedisTemplate redisTemplate = Mockito.mock(ReactiveStringRedisTemplate.class);
        ReactiveValueOperations<String, String> valueOps = Mockito.mock(ReactiveValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(eq("api:nonce:ak_demo:n-1"), eq("1"), any(Duration.class)))
                .thenReturn(Mono.just(true))
                .thenReturn(Mono.just(false));

        ReplayProtectFilter filter = new ReplayProtectFilter(redisTemplate, new GatewayGovernanceProperties());

        MockServerWebExchange first = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_demo")
                        .header(GatewayConstants.HEADER_NONCE, "n-1")
                        .build()
        );
        AtomicBoolean passed = new AtomicBoolean(false);
        filter.filter(first, ex -> {
            passed.set(true);
            return Mono.empty();
        }).block();
        assertTrue(passed.get());
        assertNull(first.getResponse().getStatusCode());

        MockServerWebExchange replay = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_demo")
                        .header(GatewayConstants.HEADER_NONCE, "n-1")
                        .build()
        );
        filter.filter(replay, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.FORBIDDEN, replay.getResponse().getStatusCode());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testRateLimitFilterAllowsWithinLimitAndReturns429WhenExceeded() {
        ReactiveStringRedisTemplate redisTemplate = Mockito.mock(ReactiveStringRedisTemplate.class);
        when(redisTemplate.execute(any(RedisScript.class), any(List.class), any(List.class)))
                .thenReturn(Flux.just(4L))
                .thenReturn(Flux.just(-1L));

        RateLimitFilter filter = new RateLimitFilter(redisTemplate, new GatewayGovernanceProperties());

        MockServerWebExchange okExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_demo")
                        .build()
        );
        AtomicBoolean passed = new AtomicBoolean(false);
        filter.filter(okExchange, ex -> {
            passed.set(true);
            return Mono.empty();
        }).block();
        assertTrue(passed.get());
        assertEquals("4", okExchange.getResponse().getHeaders().getFirst(GatewayConstants.HEADER_RATE_LIMIT_REMAINING));

        MockServerWebExchange limitedExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello")
                        .header(GatewayConstants.HEADER_ACCESS_KEY, "ak_demo")
                        .build()
        );
        filter.filter(limitedExchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, limitedExchange.getResponse().getStatusCode());
    }

    @Test
    void testDynamicRouteFilterStillWorks() {
        DynamicRouteFilter filter = new DynamicRouteFilter();
        InterfaceRpcService interfaceRpcService = Mockito.mock(InterfaceRpcService.class);
        filter.setInterfaceRpcService(interfaceRpcService);

        InterfaceInfoDTO info = new InterfaceInfoDTO();
        info.setId(1L);
        info.setRequestPath("/open/hello");
        info.setTargetUrl("http://127.0.0.1:8101/demo/hello");
        info.setMethod("GET");
        info.setStatus(1);
        when(interfaceRpcService.getPublishedInterface("/open/hello", "GET")).thenReturn(info);

        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/open/hello?name=zby").build());
        filter.filter(exchange, ex -> Mono.empty()).block();
        assertEquals(URI.create("http://127.0.0.1:8101/demo/hello?name=zby"),
                exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR));
    }
}
