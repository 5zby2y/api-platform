package com.zby.api.sdk;

import com.sun.net.httpserver.HttpServer;
import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.utils.SignUtils;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
class ApiClientTest {

    @Test
    void testApiClientSignsAndInvokesGateway() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/open/hello", exchange -> {
            String ak = exchange.getRequestHeaders().getFirst(GatewayConstants.HEADER_ACCESS_KEY);
            String ts = exchange.getRequestHeaders().getFirst(GatewayConstants.HEADER_TIMESTAMP);
            String nonce = exchange.getRequestHeaders().getFirst(GatewayConstants.HEADER_NONCE);
            String sign = exchange.getRequestHeaders().getFirst(GatewayConstants.HEADER_SIGN);

            String content = SignUtils.buildSignContent(exchange.getRequestMethod(), exchange.getRequestURI().getPath(), exchange.getRequestURI().getRawQuery(), ak, ts, nonce);
            boolean valid = SignUtils.verify("sk_test", content, sign);
            String body = valid ? "Hello, sdk" : "bad_sign";
            int code = valid ? 200 : 401;

            exchange.getResponseHeaders().add(GatewayConstants.HEADER_REQUEST_ID, "req-test-1");
            exchange.getResponseHeaders().add(GatewayConstants.HEADER_RATE_LIMIT_REMAINING, "4");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(code, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        try {
            int port = server.getAddress().getPort();
            ApiClient client = new ApiClient("http://127.0.0.1:" + port, "ak_test", "sk_test");
            ApiInvokeResult result = client.get("/open/hello", Collections.singletonMap("name", "sdk"));
            assertEquals(200, result.getStatusCode());
            assertEquals("Hello, sdk", result.getBody());
            assertEquals("req-test-1", result.getRequestId());
            assertEquals("4", result.getRateLimitRemaining());
            log.info("{} statusCode: {}",result.toString(), result.getStatusCode());
        } finally {
            server.stop(0);
        }
    }
}
