package com.zby.api.sdk;

import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.utils.SignUtils;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 开放平台 Java 客户端（基于 JDK 11 HttpClient，自动完成 Timestamp / Nonce / HMAC-SHA256 签名）
 */
public class ApiClient {

    private final String gatewayUrl;
    private final String accessKey;
    private final String secretKey;
    private final long readTimeoutMs;
    private final HttpClient httpClient;

    public ApiClient(String gatewayUrl, String accessKey, String secretKey) {
        this(gatewayUrl, accessKey, secretKey, 3000, 5000);
    }

    public ApiClient(String gatewayUrl, String accessKey, String secretKey, long connectTimeoutMs, long readTimeoutMs) {
        this.gatewayUrl = trimTrailingSlash(gatewayUrl);
        this.accessKey = accessKey;
        this.secretKey = secretKey;
        this.readTimeoutMs = readTimeoutMs;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build();
    }

    public ApiInvokeResult get(String path, Map<String, String> queryParams) {
        return invoke("GET", path, buildRawQuery(queryParams), null);
    }

    public ApiInvokeResult post(String path, Map<String, String> queryParams, String jsonBody) {
        return invoke("POST", path, buildRawQuery(queryParams), jsonBody);
    }

    public ApiInvokeResult invoke(String method, String path, String rawQuery, String jsonBody) {
        String normalizedMethod = method == null ? "GET" : method.toUpperCase();
        String normalizedPath = path != null && path.startsWith("/") ? path : "/" + (path == null ? "" : path);
        String normalizedQuery = rawQuery == null ? "" : rawQuery.replaceFirst("^\\?", "");

        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String nonce = UUID.randomUUID().toString().replace("-", "");
        String signContent = SignUtils.buildSignContent(normalizedMethod, normalizedPath, normalizedQuery, accessKey, timestamp, nonce);
        String sign = SignUtils.sign(secretKey, signContent);

        String fullUrl = gatewayUrl + normalizedPath + (normalizedQuery.isEmpty() ? "" : "?" + normalizedQuery);
        HttpRequest.BodyPublisher bodyPublisher = (jsonBody == null || jsonBody.isEmpty())
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8);

        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(fullUrl))
                .timeout(Duration.ofMillis(readTimeoutMs))
                .header(GatewayConstants.HEADER_ACCESS_KEY, accessKey)
                .header(GatewayConstants.HEADER_TIMESTAMP, timestamp)
                .header(GatewayConstants.HEADER_NONCE, nonce)
                .header(GatewayConstants.HEADER_SIGN, sign)
                .method(normalizedMethod, bodyPublisher);

        if (jsonBody != null && !jsonBody.isEmpty()) {
            reqBuilder.header("Content-Type", "application/json");
        }

        long start = System.currentTimeMillis();
        try {
            HttpResponse<String> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long costMs = System.currentTimeMillis() - start;
            String requestId = response.headers().firstValue(GatewayConstants.HEADER_REQUEST_ID).orElse("");
            String remaining = response.headers().firstValue(GatewayConstants.HEADER_RATE_LIMIT_REMAINING).orElse(null);
            return new ApiInvokeResult(response.statusCode(), requestId, remaining, costMs, response.body());
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new RuntimeException("调用开放接口失败: " + e.getMessage(), e);
        }
    }

    public static String buildRawQuery(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        return params.entrySet().stream()
                .map(e -> urlEncode(e.getKey()) + "=" + urlEncode(e.getValue() == null ? "" : e.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String urlEncode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }

    private static String trimTrailingSlash(String url) {
        return url != null && url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
