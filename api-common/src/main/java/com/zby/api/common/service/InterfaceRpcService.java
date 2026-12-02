package com.zby.api.common.service;

import com.zby.api.common.dto.InterfaceInfoDTO;

public interface InterfaceRpcService {

    InterfaceInfoDTO getPublishedInterface(String requestPath, String method);

    /**
     * 校验用户是否已开通该接口且剩余调用次数大于 0
     */
    boolean hasQuota(Long userId, Long interfaceId);

    /**
     * 原子扣减 1 次调用配额并累加总调用次数
     */
    boolean deductQuota(Long userId, Long interfaceId);
}
