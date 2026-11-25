package com.zby.api.interfaceinfo.rpc;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.mapper.InterfaceInfoMapper;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.BeanUtils;

@DubboService
public class InterfaceRpcServiceImpl
        implements InterfaceRpcService {

    private final InterfaceInfoMapper
            interfaceInfoMapper;

    public InterfaceRpcServiceImpl(
            InterfaceInfoMapper interfaceInfoMapper
    ) {

        this.interfaceInfoMapper =
                interfaceInfoMapper;
    }

    @Override
    public InterfaceInfoDTO
    getPublishedInterface(
            String requestPath,
            String method
    ) {

        InterfaceInfo info =
                interfaceInfoMapper.selectOne(
                        new LambdaQueryWrapper
                                <InterfaceInfo>()

                                .eq(
                                        InterfaceInfo
                                                ::getRequestPath,
                                        requestPath
                                )

                                .eq(
                                        InterfaceInfo
                                                ::getMethod,
                                        method.toUpperCase()
                                )

                                .eq(
                                        InterfaceInfo
                                                ::getStatus,
                                        1
                                )
                );

        if (info == null) {
            return null;
        }

        InterfaceInfoDTO dto =
                new InterfaceInfoDTO();

        BeanUtils.copyProperties(
                info,
                dto
        );

        return dto;
    }
}