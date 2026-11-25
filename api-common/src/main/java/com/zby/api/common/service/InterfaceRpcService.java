package com.zby.api.common.service;

import com.zby.api.common.dto.InterfaceInfoDTO;

public interface InterfaceRpcService {

    InterfaceInfoDTO getPublishedInterface(String requestPath, String method);
}