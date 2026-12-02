package com.zby.api.interfaceinfo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户与接口的调用授权及配额表
 */
@Data
@TableName("user_interface_info")
public class UserInterfaceInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long interfaceId;

    /** 累计调用次数 */
    private Integer totalNum;

    /** 剩余可调用次数 */
    private Integer leftNum;

    /** 0 禁用，1 正常 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDelete;
}
