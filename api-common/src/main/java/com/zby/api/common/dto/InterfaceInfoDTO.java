package com.zby.api.common.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class InterfaceInfoDTO
        implements Serializable {

    private Long id;

    private String name;

    private String requestPath;

    private String targetUrl;

    private String method;

    private Integer status;

    private Long userId;
}