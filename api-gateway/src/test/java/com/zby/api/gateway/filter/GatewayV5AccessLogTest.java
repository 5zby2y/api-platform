package com.zby.api.gateway.filter;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.dto.InvokeLogDTO;
import com.zby.api.common.service.InterfaceRpcService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GatewayV5AccessLogTest {

    @Test
    void testAccessLogFilterAddsRequestIdAndRecordsAsyncLog() throws Exception {
        AccessLogFilter filter = new AccessLogFilter();
        InterfaceRpcService rpcService = Mockito.mock(InterfaceRpcService.class);
        CountDownLatch latch = new CountDownLatch(1);
        doAnswer(inv -> {
            latch.countDown();
            return null;
        }).when(rpcService).recordInvokeLog(any(InvokeLogDTO.class));
        filter.setInterfaceRpcService(rpcService);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/open/hello").header(GatewayConstants.HEADER_ACCESS_KEY, "ak_1").build());
        InterfaceInfoDTO info = new InterfaceInfoDTO();
        info.setId(9L);
        exchange.getAttributes().put(GatewayConstants.ATTR_USER_ID, 2L);
        exchange.getAttributes().put(GatewayConstants.ATTR_INTERFACE_INFO, info);

        filter.filter(exchange, ex -> {
            ex.getResponse().setStatusCode(HttpStatus.OK);
            return Mono.empty();
        }).block();

        String requestId = exchange.getResponse().getHeaders().getFirst(GatewayConstants.HEADER_REQUEST_ID);
        assertNotNull(requestId);
        assertFalse(requestId.isEmpty());
        assertTrue(latch.await(3, TimeUnit.SECONDS));

        ArgumentCaptor<InvokeLogDTO> captor = ArgumentCaptor.forClass(InvokeLogDTO.class);
        verify(rpcService, times(1)).recordInvokeLog(captor.capture());
        assertEquals(requestId, captor.getValue().getRequestId());
        assertEquals(Long.valueOf(2L), captor.getValue().getUserId());
        assertEquals(Long.valueOf(9L), captor.getValue().getInterfaceId());
        assertEquals(Integer.valueOf(200), captor.getValue().getStatusCode());
    }
}
