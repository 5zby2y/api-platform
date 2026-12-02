package com.zby.api.interfaceinfo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.mapper.InterfaceInfoMapper;
import com.zby.api.interfaceinfo.service.InterfaceInfoService;
import org.springframework.stereotype.Service;

@Service
public class InterfaceInfoServiceImpl extends ServiceImpl<InterfaceInfoMapper, InterfaceInfo> implements InterfaceInfoService {

    @Override
    public void publish(Long id) {
        InterfaceInfo info = getById(id);
        if (info == null) {
            throw new RuntimeException("接口不存在");
        }
        // 唯一性校验：同一 requestPath + method 同时只允许存在一条已发布接口，避免网关查询冲突
        Long duplicateCount = baseMapper.selectCount(
                new LambdaQueryWrapper<InterfaceInfo>()
                        .eq(InterfaceInfo::getRequestPath, info.getRequestPath())
                        .eq(InterfaceInfo::getMethod, info.getMethod().toUpperCase())
                        .eq(InterfaceInfo::getStatus, 1)
                        .ne(InterfaceInfo::getId, id)
        );
        if (duplicateCount != null && duplicateCount > 0) {
            throw new RuntimeException("已存在相同路径和请求方法的已发布接口，请先下线冲突接口");
        }
        info.setMethod(info.getMethod().toUpperCase());
        info.setStatus(1);
        updateById(info);
    }

    @Override
    public void offline(Long id) {
        InterfaceInfo info = getById(id);
        if (info == null) {
            throw new RuntimeException("接口不存在");
        }
        info.setStatus(0);
        updateById(info);
    }
}
