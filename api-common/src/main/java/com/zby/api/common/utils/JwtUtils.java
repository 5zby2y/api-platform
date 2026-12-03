package com.zby.api.common.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.zby.api.common.dto.JwtClaims;

import java.time.Instant;
import java.util.Date;

/**
 * 基于 Auth0 java-jwt 实现的企业级 HS256 JWT 工具类（对外方法签名与 v0.4 完全保持兼容）
 */
public final class JwtUtils {

    private JwtUtils() {
    }

    public static String generateToken(Long userId, String username, String role, String secret, long expireSeconds) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expireSeconds);
        return JWT.create()
                .withSubject(String.valueOf(userId))
                .withClaim("username", username == null ? "" : username)
                .withClaim("role", role == null ? "" : role)
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(expiresAt))
                .sign(Algorithm.HMAC256(secret));
    }

    /**
     * 验签并解析 JWT，格式错误、签名不匹配或已过期均返回 null
     */
    public static JwtClaims verifyAndParse(String token, String secret) {
        if (token == null || secret == null) {
            return null;
        }
        try {
            DecodedJWT decoded = JWT.require(Algorithm.HMAC256(secret)).build().verify(token);
            Long userId = Long.parseLong(decoded.getSubject());
            String username = decoded.getClaim("username").asString();
            String role = decoded.getClaim("role").asString();
            long exp = decoded.getExpiresAt().toInstant().getEpochSecond();
            return new JwtClaims(userId, username == null ? "" : username, role == null ? "" : role, exp);
        } catch (JWTVerificationException | NumberFormatException | NullPointerException e) {
            return null;
        }
    }
}
