package com.zby.api.common.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 网关上报给接口服务的开放 API 调用日志 DTO
 */
@Data
public class InvokeLogDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String requestId;

    private Long userId;

    private String accessKey;

    private Long interfaceId;

    private String requestPath;

    private String method;

    private Integer statusCode;

    private Long costMs;

    private String clientIp;

    private String errorMsg;
}
