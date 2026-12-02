package com.zby.api.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 解析后的 JWT 载荷信息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class JwtClaims implements Serializable {

    private Long userId;

    private String username;

    private String role;

    private long exp;
}
