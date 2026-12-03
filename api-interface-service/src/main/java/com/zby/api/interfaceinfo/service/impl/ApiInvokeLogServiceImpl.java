package com.zby.api.interfaceinfo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.api.common.dto.InvokeLogDTO;
import com.zby.api.interfaceinfo.entity.ApiInvokeLog;
import com.zby.api.interfaceinfo.mapper.ApiInvokeLogMapper;
import com.zby.api.interfaceinfo.service.ApiInvokeLogService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ApiInvokeLogServiceImpl extends ServiceImpl<ApiInvokeLogMapper, ApiInvokeLog> implements ApiInvokeLogService {

    @Override
    public void record(InvokeLogDTO logDTO) {
        if (logDTO == null) {
            return;
        }
        ApiInvokeLog entity = new ApiInvokeLog();
        BeanUtils.copyProperties(logDTO, entity);
        baseMapper.insert(entity);
    }

    @Override
    public List<ApiInvokeLog> listRecentByUser(Long userId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        return baseMapper.selectList(new LambdaQueryWrapper<ApiInvokeLog>().eq(ApiInvokeLog::getUserId, userId).orderByDesc(ApiInvokeLog::getId).last("LIMIT " + safeLimit));
    }

    @Override
    public List<ApiInvokeLog> listRecentAll(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        return baseMapper.selectList(new LambdaQueryWrapper<ApiInvokeLog>().orderByDesc(ApiInvokeLog::getId).last("LIMIT " + safeLimit));
    }
}
