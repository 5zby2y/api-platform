package com.zby.api.common.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class UserDTO implements Serializable {

    private Long id;

    private String username;

    private String role;

    private String accessKey;

    private Integer status;
}
