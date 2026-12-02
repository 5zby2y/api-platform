package com.zby.api.interfaceinfo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.entity.UserInterfaceInfo;
import com.zby.api.interfaceinfo.mapper.InterfaceInfoMapper;
import com.zby.api.interfaceinfo.mapper.UserInterfaceInfoMapper;
import com.zby.api.interfaceinfo.service.UserInterfaceInfoService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserInterfaceInfoServiceImpl
        extends ServiceImpl<UserInterfaceInfoMapper, UserInterfaceInfo>
        implements UserInterfaceInfoService {

    private final InterfaceInfoMapper interfaceInfoMapper;

    public UserInterfaceInfoServiceImpl(InterfaceInfoMapper interfaceInfoMapper) {
        this.interfaceInfoMapper = interfaceInfoMapper;
    }

    @Override
    public UserInterfaceInfo grantQuota(Long userId, Long interfaceId, Integer addNum) {
        InterfaceInfo info = interfaceInfoMapper.selectById(interfaceId);
        if (info == null) {
            throw new RuntimeException("接口不存在");
        }
        UserInterfaceInfo record = baseMapper.selectOne(
                new LambdaQueryWrapper<UserInterfaceInfo>()
                        .eq(UserInterfaceInfo::getUserId, userId)
                        .eq(UserInterfaceInfo::getInterfaceId, interfaceId)
        );
        if (record == null) {
            record = new UserInterfaceInfo();
            record.setUserId(userId);
            record.setInterfaceId(interfaceId);
            record.setTotalNum(0);
            record.setLeftNum(addNum);
            record.setStatus(1);
            baseMapper.insert(record);
        } else {
            record.setLeftNum(record.getLeftNum() + addNum);
            record.setStatus(1);
            baseMapper.updateById(record);
        }
        return record;
    }

    @Override
    public List<UserInterfaceInfo> listByUserId(Long userId) {
        return baseMapper.selectList(
                new LambdaQueryWrapper<UserInterfaceInfo>().eq(UserInterfaceInfo::getUserId, userId)
        );
    }

    @Override
    public boolean hasQuota(Long userId, Long interfaceId) {
        if (userId == null || interfaceId == null) {
            return false;
        }
        Long count = baseMapper.selectCount(
                new LambdaQueryWrapper<UserInterfaceInfo>()
                        .eq(UserInterfaceInfo::getUserId, userId)
                        .eq(UserInterfaceInfo::getInterfaceId, interfaceId)
                        .eq(UserInterfaceInfo::getStatus, 1)
                        .gt(UserInterfaceInfo::getLeftNum, 0)
        );
        return count != null && count > 0;
    }

    @Override
    public boolean deductQuota(Long userId, Long interfaceId) {
        if (userId == null || interfaceId == null) {
            return false;
        }
        return baseMapper.deductQuotaAtomically(userId, interfaceId) > 0;
    }
}
