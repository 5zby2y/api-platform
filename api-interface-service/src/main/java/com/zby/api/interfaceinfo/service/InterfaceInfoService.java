package com.zby.api.interfaceinfo.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;

public interface InterfaceInfoService
        extends IService<InterfaceInfo> {

    void publish(Long id);

    void offline(Long id);
}