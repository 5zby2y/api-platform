package com.zby.api.interfaceinfo.controller;

import com.zby.api.common.common.BaseResponse;
import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.model.InterfaceInvokeRequest;
import com.zby.api.interfaceinfo.service.InterfaceInfoService;
import com.zby.api.sdk.ApiClient;
import com.zby.api.sdk.ApiInvokeResult;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/interface")
public class InterfaceInfoController {

    private final InterfaceInfoService interfaceInfoService;

    @DubboReference(check = false)
    private UserRpcService userRpcService;

    @Value("${api.gateway.base-url:http://127.0.0.1:8080}")
    private String gatewayBaseUrl;

    public InterfaceInfoController(InterfaceInfoService interfaceInfoService) {
        this.interfaceInfoService = interfaceInfoService;
    }

    @PostMapping("/add")
    public BaseResponse<Long> add(@RequestBody InterfaceInfo interfaceInfo, @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId) {
        interfaceInfo.setUserId(currentUserId);
        interfaceInfo.setMethod(interfaceInfo.getMethod() == null ? "GET" : interfaceInfo.getMethod().toUpperCase());
        interfaceInfo.setStatus(0);
        interfaceInfoService.save(interfaceInfo);
        return BaseResponse.success(interfaceInfo.getId());
    }

    @PostMapping("/update")
    public BaseResponse<Boolean> update(@RequestBody InterfaceInfo interfaceInfo, @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId, @RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole) {
        checkOwnership(interfaceInfo.getId(), currentUserId, currentUserRole);
        return BaseResponse.success(interfaceInfoService.updateById(interfaceInfo));
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Boolean> delete(@PathVariable Long id, @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId, @RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole) {
        checkOwnership(id, currentUserId, currentUserRole);
        return BaseResponse.success(interfaceInfoService.removeById(id));
    }

    @GetMapping("/{id}")
    public BaseResponse<InterfaceInfo> get(@PathVariable Long id) {
        return BaseResponse.success(interfaceInfoService.getById(id));
    }

    @GetMapping("/list")
    public BaseResponse<List<InterfaceInfo>> list() {
        return BaseResponse.success(interfaceInfoService.list());
    }

    @PostMapping("/{id}/publish")
    public BaseResponse<Boolean> publish(@PathVariable Long id, @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId, @RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole) {
        checkOwnership(id, currentUserId, currentUserRole);
        interfaceInfoService.publish(id);
        return BaseResponse.success(true);
    }

    @PostMapping("/{id}/offline")
    public BaseResponse<Boolean> offline(@PathVariable Long id, @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId, @RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole) {
        checkOwnership(id, currentUserId, currentUserRole);
        interfaceInfoService.offline(id);
        return BaseResponse.success(true);
    }

    /**
     * 安全在线调试：由平台后端查出登录用户的 AK/SK 并使用 api-client-sdk 签名调用网关，前端零接触 SecretKey
     */
    @PostMapping("/{id}/invoke")
    public BaseResponse<ApiInvokeResult> invoke(@PathVariable Long id, @RequestBody(required = false) InterfaceInvokeRequest request, @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId) {
        InterfaceInfo info = interfaceInfoService.getById(id);
        if (info == null || !Integer.valueOf(1).equals(info.getStatus())) {
            throw new RuntimeException("接口不存在或未发布");
        }
        UserAuthDTO userAuth = userRpcService.getUserAuthById(currentUserId);
        if (userAuth == null) {
            throw new RuntimeException("当前用户无效或已被禁用");
        }
        String rawQuery = request == null ? "" : request.getRawQuery();
        String body = request == null ? null : request.getBody();
        ApiClient client = new ApiClient(gatewayBaseUrl, userAuth.getAccessKey(), userAuth.getSecretKey());
        return BaseResponse.success(client.invoke(info.getMethod(), info.getRequestPath(), rawQuery, body));
    }

    private void checkOwnership(Long interfaceId, Long currentUserId, String currentUserRole) {
        InterfaceInfo existing = interfaceInfoService.getById(interfaceId);
        if (existing == null) {
            throw new RuntimeException("接口不存在");
        }
        boolean isAdmin = GatewayConstants.ROLE_ADMIN.equalsIgnoreCase(currentUserRole);
        boolean isOwner = existing.getUserId() != null && existing.getUserId().equals(currentUserId);
        if (!isAdmin && !isOwner) {
            throw new RuntimeException("无权操作他人创建的接口");
        }
    }
}
