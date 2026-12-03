package com.zby.api.interfaceinfo.model;

import lombok.Data;

@Data
public class InterfaceInvokeRequest {

    /** Query 参数字符串（不含问号，例如 name=zby） */
    private String rawQuery;

    /** 可选 JSON 请求体（POST/PUT 使用） */
    private String body;
}
