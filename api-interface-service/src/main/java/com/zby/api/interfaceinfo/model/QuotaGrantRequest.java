package com.zby.api.interfaceinfo.model;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class QuotaGrantRequest {

    @NotNull(message = "interfaceId 不能为空")
    private Long interfaceId;

    @NotNull(message = "addNum 不能为空")
    @Min(value = 1, message = "充值次数必须大于 0")
    private Integer addNum;
}
