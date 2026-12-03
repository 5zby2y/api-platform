package com.zby.api.common.service;

import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.dto.InvokeLogDTO;

public interface InterfaceRpcService {

    InterfaceInfoDTO getPublishedInterface(String requestPath, String method);

    boolean hasQuota(Long userId, Long interfaceId);

    boolean deductQuota(Long userId, Long interfaceId);

    /** 异步落库开放 API 调用流水日志 */
    void recordInvokeLog(InvokeLogDTO logDTO);
}
