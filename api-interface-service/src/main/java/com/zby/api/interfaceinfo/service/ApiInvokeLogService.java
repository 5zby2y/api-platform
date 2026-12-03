package com.zby.api.interfaceinfo.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.api.common.dto.InvokeLogDTO;
import com.zby.api.interfaceinfo.entity.ApiInvokeLog;

import java.util.List;

public interface ApiInvokeLogService extends IService<ApiInvokeLog> {

    void record(InvokeLogDTO logDTO);

    List<ApiInvokeLog> listRecentByUser(Long userId, int limit);

    List<ApiInvokeLog> listRecentAll(int limit);
}
