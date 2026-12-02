package com.zby.api.interfaceinfo.controller;

import com.zby.api.common.common.BaseResponse;
import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.service.InterfaceInfoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/interface")
public class InterfaceInfoController {

    private final InterfaceInfoService interfaceInfoService;

    public InterfaceInfoController(InterfaceInfoService interfaceInfoService) {
        this.interfaceInfoService = interfaceInfoService;
    }

    @PostMapping("/add")
    public BaseResponse<Long> add(
            @RequestBody InterfaceInfo interfaceInfo,
            @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId) {
        interfaceInfo.setUserId(currentUserId);
        interfaceInfo.setMethod(interfaceInfo.getMethod() == null ? "GET" : interfaceInfo.getMethod().toUpperCase());
        interfaceInfo.setStatus(0);
        interfaceInfoService.save(interfaceInfo);
        return BaseResponse.success(interfaceInfo.getId());
    }

    @PostMapping("/update")
    public BaseResponse<Boolean> update(
            @RequestBody InterfaceInfo interfaceInfo,
            @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId,
            @RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole) {
        checkOwnership(interfaceInfo.getId(), currentUserId, currentUserRole);
        return BaseResponse.success(interfaceInfoService.updateById(interfaceInfo));
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Boolean> delete(
            @PathVariable Long id,
            @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId,
            @RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole) {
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
    public BaseResponse<Boolean> publish(
            @PathVariable Long id,
            @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId,
            @RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole) {
        checkOwnership(id, currentUserId, currentUserRole);
        interfaceInfoService.publish(id);
        return BaseResponse.success(true);
    }

    @PostMapping("/{id}/offline")
    public BaseResponse<Boolean> offline(
            @PathVariable Long id,
            @RequestHeader(GatewayConstants.HEADER_USER_ID) Long currentUserId,
            @RequestHeader(GatewayConstants.HEADER_USER_ROLE) String currentUserRole) {
        checkOwnership(id, currentUserId, currentUserRole);
        interfaceInfoService.offline(id);
        return BaseResponse.success(true);
    }

    /**
     * 归属权校验：仅接口创建者本人或 ADMIN 角色可执行变更操作
     */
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
