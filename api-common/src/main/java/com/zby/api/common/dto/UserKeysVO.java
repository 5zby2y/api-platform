package com.zby.api.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 仅限登录本人查询的 AK/SK 凭证视图
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserKeysVO implements Serializable {

    private String accessKey;

    private String secretKey;
}
