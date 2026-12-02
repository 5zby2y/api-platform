package com.zby.api.common.utils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

/**
 * 开放 API 请求签名工具类（HMAC-SHA256）
 */
public final class SignUtils {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private SignUtils() {
    }

    /**
     * 构造 v0.2 基础 4 要素待签名字符串：METHOD\nPATH\nQUERY\nACCESS_KEY
     */
    public static String buildSignContent(String method, String path, String rawQuery, String accessKey) {
        return normalizeMethod(method) + "\n" + safe(path) + "\n" + safe(rawQuery) + "\n" + safe(accessKey);
    }

    /**
     * 构造 v0.3 防重放 6 要素待签名字符串：METHOD\nPATH\nQUERY\nACCESS_KEY\nTIMESTAMP\nNONCE
     */
    public static String buildSignContent(
            String method, String path, String rawQuery, String accessKey, String timestamp, String nonce) {
        return normalizeMethod(method) + "\n" + safe(path) + "\n" + safe(rawQuery)
                + "\n" + safe(accessKey) + "\n" + safe(timestamp) + "\n" + safe(nonce);
    }

    /**
     * 使用 SecretKey 对内容计算 HMAC-SHA256 十六进制小写签名
     */
    public static String sign(String secretKey, String content) {
        if (secretKey == null || content == null) {
            throw new IllegalArgumentException("secretKey 和 content 不能为空");
        }
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(keySpec);
            byte[] rawHmac = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
            return toHex(rawHmac);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("计算 HMAC-SHA256 签名失败", e);
        }
    }

    /**
     * 常量时间比对签名，防止时序攻击
     */
    public static boolean verify(String secretKey, String content, String providedSign) {
        if (secretKey == null || content == null || providedSign == null || providedSign.isEmpty()) {
            return false;
        }
        String expected = sign(secretKey, content);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSign.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String normalizeMethod(String method) {
        return method == null ? "" : method.toUpperCase();
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
