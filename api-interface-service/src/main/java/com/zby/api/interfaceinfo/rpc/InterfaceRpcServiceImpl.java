package com.zby.api.interfaceinfo.rpc;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.mapper.InterfaceInfoMapper;
import com.zby.api.interfaceinfo.service.UserInterfaceInfoService;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.BeanUtils;

@DubboService
public class InterfaceRpcServiceImpl implements InterfaceRpcService {

    private final InterfaceInfoMapper interfaceInfoMapper;
    private final UserInterfaceInfoService userInterfaceInfoService;

    public InterfaceRpcServiceImpl(
            InterfaceInfoMapper interfaceInfoMapper,
            UserInterfaceInfoService userInterfaceInfoService) {
        this.interfaceInfoMapper = interfaceInfoMapper;
        this.userInterfaceInfoService = userInterfaceInfoService;
    }

    @Override
    public InterfaceInfoDTO getPublishedInterface(String requestPath, String method) {
        InterfaceInfo info = interfaceInfoMapper.selectOne(
                new LambdaQueryWrapper<InterfaceInfo>()
                        .eq(InterfaceInfo::getRequestPath, requestPath)
                        .eq(InterfaceInfo::getMethod, method.toUpperCase())
                        .eq(InterfaceInfo::getStatus, 1)
        );
        if (info == null) {
            return null;
        }
        InterfaceInfoDTO dto = new InterfaceInfoDTO();
        BeanUtils.copyProperties(info, dto);
        return dto;
    }

    @Override
    public boolean hasQuota(Long userId, Long interfaceId) {
        return userInterfaceInfoService.hasQuota(userId, interfaceId);
    }

    @Override
    public boolean deductQuota(Long userId, Long interfaceId) {
        return userInterfaceInfoService.deductQuota(userId, interfaceId);
    }
}
