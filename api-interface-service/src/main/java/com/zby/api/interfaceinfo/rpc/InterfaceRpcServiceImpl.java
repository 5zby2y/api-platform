package com.zby.api.interfaceinfo.rpc;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.dto.InvokeLogDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.mapper.InterfaceInfoMapper;
import com.zby.api.interfaceinfo.service.ApiInvokeLogService;
import com.zby.api.interfaceinfo.service.UserInterfaceInfoService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * 纯粹的接口 RPC 业务实现（由 InterfaceRpcConfig 按 api.rpc.type 配置决定走 Dubbo 或自研 Netty RPC）
 */
@Service("interfaceRpcBizService")
public class InterfaceRpcServiceImpl implements InterfaceRpcService {

    private final InterfaceInfoMapper interfaceInfoMapper;
    private final UserInterfaceInfoService userInterfaceInfoService;
    private final ApiInvokeLogService apiInvokeLogService;

    public InterfaceRpcServiceImpl(InterfaceInfoMapper interfaceInfoMapper, UserInterfaceInfoService userInterfaceInfoService, ApiInvokeLogService apiInvokeLogService) {
        this.interfaceInfoMapper = interfaceInfoMapper;
        this.userInterfaceInfoService = userInterfaceInfoService;
        this.apiInvokeLogService = apiInvokeLogService;
    }

    @Override
    public InterfaceInfoDTO getPublishedInterface(String requestPath, String method) {
        InterfaceInfo info = interfaceInfoMapper.selectOne(new LambdaQueryWrapper<InterfaceInfo>().eq(InterfaceInfo::getRequestPath, requestPath).eq(InterfaceInfo::getMethod, method.toUpperCase()).eq(InterfaceInfo::getStatus, 1));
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

    @Override
    public void recordInvokeLog(InvokeLogDTO logDTO) {
        apiInvokeLogService.record(logDTO);
    }
}
