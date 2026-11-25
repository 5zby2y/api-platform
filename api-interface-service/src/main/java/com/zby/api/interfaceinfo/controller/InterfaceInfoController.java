package com.zby.api.interfaceinfo.controller;

import com.zby.api.common.common.BaseResponse;
import com.zby.api.interfaceinfo.entity.InterfaceInfo;
import com.zby.api.interfaceinfo.service.InterfaceInfoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/interface")
public class InterfaceInfoController {

    private final InterfaceInfoService
            interfaceInfoService;

    public InterfaceInfoController(
            InterfaceInfoService
                    interfaceInfoService
    ) {
        this.interfaceInfoService =
                interfaceInfoService;
    }

    @PostMapping("/add")
    public BaseResponse<Long> add(
            @RequestBody
            InterfaceInfo interfaceInfo
    ) {

        interfaceInfo.setStatus(0);

        interfaceInfoService.save(
                interfaceInfo
        );

        return BaseResponse.success(
                interfaceInfo.getId()
        );
    }

    @PostMapping("/update")
    public BaseResponse<Boolean> update(
            @RequestBody
            InterfaceInfo interfaceInfo
    ) {

        return BaseResponse.success(
                interfaceInfoService
                        .updateById(
                                interfaceInfo
                        )
        );
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Boolean> delete(
            @PathVariable Long id
    ) {

        return BaseResponse.success(
                interfaceInfoService
                        .removeById(id)
        );
    }

    @GetMapping("/{id}")
    public BaseResponse<InterfaceInfo> get(
            @PathVariable Long id
    ) {

        return BaseResponse.success(
                interfaceInfoService
                        .getById(id)
        );
    }

    @GetMapping("/list")
    public BaseResponse<List<InterfaceInfo>>
    list() {

        return BaseResponse.success(
                interfaceInfoService.list()
        );
    }

    @PostMapping("/{id}/publish")
    public BaseResponse<Boolean> publish(
            @PathVariable Long id
    ) {

        interfaceInfoService.publish(id);

        return BaseResponse.success(true);
    }

    @PostMapping("/{id}/offline")
    public BaseResponse<Boolean> offline(
            @PathVariable Long id
    ) {

        interfaceInfoService.offline(id);

        return BaseResponse.success(true);
    }
}