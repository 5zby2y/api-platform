package com.zby.api.sdk;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 开放 API 调用统一返回结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiInvokeResult implements Serializable {

    private int statusCode;

    private String requestId;

    private String rateLimitRemaining;

    private long costMs;

    private String body;
}
