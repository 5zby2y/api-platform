package com.zby.api.interfaceinfo.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.api.interfaceinfo.entity.UserInterfaceInfo;

import java.util.List;

public interface UserInterfaceInfoService extends IService<UserInterfaceInfo> {

    UserInterfaceInfo grantQuota(Long userId, Long interfaceId, Integer addNum);

    List<UserInterfaceInfo> listByUserId(Long userId);

    boolean hasQuota(Long userId, Long interfaceId);

    boolean deductQuota(Long userId, Long interfaceId);
}
