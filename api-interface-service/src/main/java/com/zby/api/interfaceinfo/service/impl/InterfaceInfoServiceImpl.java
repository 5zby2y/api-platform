package com.zby.api.interfaceinfo.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.mapper.InterfaceInfoMapper;
import com.zby.api.interfaceinfo.service.InterfaceInfoService;
import org.springframework.stereotype.Service;

@Service
public class InterfaceInfoServiceImpl
        extends ServiceImpl<
        InterfaceInfoMapper,
        InterfaceInfo>
        implements InterfaceInfoService {

    @Override
    public void publish(Long id) {

        InterfaceInfo info =
                getById(id);

        if (info == null) {
            throw new RuntimeException(
                    "接口不存在"
            );
        }

        info.setStatus(1);

        updateById(info);
    }

    @Override
    public void offline(Long id) {

        InterfaceInfo info =
                getById(id);

        if (info == null) {
            throw new RuntimeException(
                    "接口不存在"
            );
        }

        info.setStatus(0);

        updateById(info);
    }
}