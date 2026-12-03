package com.zby.api.interfaceinfo.controller;

import com.zby.api.common.common.BaseResponse;
import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.interfaceinfo.entity.ApiInvokeLog;
import com.zby.api.interfaceinfo.service.ApiInvokeLogService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 开放 API 调用流水日志查询
 */
@RestController
@RequestMapping("/api/interface/logs")
public class InvokeLogController {

    private final ApiInvokeLogService invokeLogService;

    public InvokeLogController(ApiInvokeLogService invokeLogService) {
        this.invokeLogService = invokeLogService;
    }

    @GetMapping("/my")
    public BaseResponse<List<ApiInvokeLog>> myLogs(@RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId, @RequestParam(defaultValue = "50") int limit) {
        return BaseResponse.success(invokeLogService.listRecentByUser(currentUserId, limit));
    }

    @GetMapping("/all")
    public BaseResponse<List<ApiInvokeLog>> allLogs(@RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole, @RequestParam(defaultValue = "50") int limit) {
        if (!GatewayConstants.ROLE_ADMIN.equalsIgnoreCase(currentUserRole)) {
            throw new RuntimeException("仅管理员可查看全平台调用日志");
        }
        return BaseResponse.success(invokeLogService.listRecentAll(limit));
    }
}
