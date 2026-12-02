package com.zby.api.common.utils;

import com.zby.api.common.dto.JwtClaims;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量级纯 JDK HS256 JWT 工具类（无第三方依赖，符合标准 Header.Payload.Signature 格式）
 */
public final class JwtUtils {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Pattern SUB_PATTERN = Pattern.compile("\"sub\":(\\d+)");
    private static final Pattern EXP_PATTERN = Pattern.compile("\"exp\":(\\d+)");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("\"username\":\"([^\"]*)\"");
    private static final Pattern ROLE_PATTERN = Pattern.compile("\"role\":\"([^\"]*)\"");

    private JwtUtils() {
    }

    public static String generateToken(Long userId, String username, String role, String secret, long expireSeconds) {
        long exp = Instant.now().getEpochSecond() + expireSeconds;
        String payloadJson = "{\"sub\":" + userId
                + ",\"username\":\"" + escape(username)
                + "\",\"role\":\"" + escape(role)
                + "\",\"exp\":" + exp + "}";

        String encodedHeader = base64UrlEncode(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String encodedPayload = base64UrlEncode(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = encodedHeader + "." + encodedPayload;
        String signature = base64UrlEncode(hmacSha256(secret, signingInput));
        return signingInput + "." + signature;
    }

    /**
     * 验签并解析 JWT，格式错误、签名不匹配或已过期均返回 null
     */
    public static JwtClaims verifyAndParse(String token, String secret) {
        if (token == null || secret == null) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        String signingInput = parts[0] + "." + parts[1];
        String expectedSig = base64UrlEncode(hmacSha256(secret, signingInput));
        if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
            return null;
        }

        try {
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            Long userId = extractLong(SUB_PATTERN, payloadJson);
            Long exp = extractLong(EXP_PATTERN, payloadJson);
            String username = extractString(USERNAME_PATTERN, payloadJson);
            String role = extractString(ROLE_PATTERN, payloadJson);
            if (userId == null || exp == null || exp < Instant.now().getEpochSecond()) {
                return null;
            }
            return new JwtClaims(userId, username, role, exp);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static byte[] hmacSha256(String secret, String content) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("JWT HS256 签名失败", e);
        }
    }

    private static String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static Long extractLong(Pattern pattern, String json) {
        Matcher m = pattern.matcher(json);
        return m.find() ? Long.parseLong(m.group(1)) : null;
    }

    private static String extractString(Pattern pattern, String json) {
        Matcher m = pattern.matcher(json);
        return m.find() ? m.group(1) : "";
    }
}
