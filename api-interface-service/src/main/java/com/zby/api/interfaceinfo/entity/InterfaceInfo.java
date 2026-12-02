package com.zby.api.interfaceinfo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("interface_info")
public class InterfaceInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private String requestPath;

    private String targetUrl;

    private String method;

    /** 请求头定义(JSON) */
    private String requestHeader;

    /** 请求参数定义(JSON数组) */
    private String requestParams;

    /** 响应头定义(JSON) */
    private String responseHeader;

    /** 响应参数与示例(JSON) */
    private String responseParams;

    /** 0 草稿，1 已发布 */
    private Integer status;

    private Long userId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDelete;
}
