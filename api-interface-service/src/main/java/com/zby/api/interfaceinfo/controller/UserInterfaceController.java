package com.zby.api.interfaceinfo.controller;

import com.zby.api.common.common.BaseResponse;
import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.interfaceinfo.entity.UserInterfaceInfo;
import com.zby.api.interfaceinfo.model.QuotaGrantRequest;
import com.zby.api.interfaceinfo.service.UserInterfaceInfoService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 用户接口开通与调用配额管理
 */
@RestController
@RequestMapping("/api/interface/quota")
public class UserInterfaceController {

    private final UserInterfaceInfoService userInterfaceInfoService;

    public UserInterfaceController(UserInterfaceInfoService userInterfaceInfoService) {
        this.userInterfaceInfoService = userInterfaceInfoService;
    }

    /**
     * 开通接口或为当前用户充值调用次数
     */
    @PostMapping("/grant")
    public BaseResponse<UserInterfaceInfo> grant(
            @Valid @RequestBody QuotaGrantRequest request,
            @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId) {
        UserInterfaceInfo record = userInterfaceInfoService.grantQuota(
                currentUserId, request.getInterfaceId(), request.getAddNum());
        return BaseResponse.success(record);
    }

    /**
     * 查询当前用户已开通接口及剩余调用次数
     */
    @GetMapping("/my")
    public BaseResponse<List<UserInterfaceInfo>> myQuotas(
            @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId) {
        return BaseResponse.success(userInterfaceInfoService.listByUserId(currentUserId));
    }
}
