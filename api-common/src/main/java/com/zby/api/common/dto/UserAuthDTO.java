package com.zby.api.common.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 仅用于内部 RPC 鉴权的凭证 DTO（包含 secretKey，禁止直接对外 HTTP 返回）
 */
@Data
public class UserAuthDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String username;

    private String accessKey;

    private String secretKey;

    private Integer status;
}
