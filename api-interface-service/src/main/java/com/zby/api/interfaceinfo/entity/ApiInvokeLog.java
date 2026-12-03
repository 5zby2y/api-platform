package com.zby.api.interfaceinfo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("api_invoke_log")
public class ApiInvokeLog {

    @TableId(type = IdType.AUTO)
    private Long id;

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

    private LocalDateTime createTime;
}
