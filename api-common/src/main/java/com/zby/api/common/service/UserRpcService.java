package com.zby.api.common.service;

import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.dto.UserDTO;

public interface UserRpcService {

    UserDTO getUserById(Long userId);

    UserDTO getUserByAccessKey(String accessKey);

    /** 内部鉴权专用：按 AccessKey 查询启用状态用户及其 SecretKey */
    UserAuthDTO getUserAuthByAccessKey(String accessKey);

    /** 内部在线调试专用：按 userId 查询启用状态用户及其 AccessKey/SecretKey */
    UserAuthDTO getUserAuthById(Long userId);

    boolean validateAccessKey(String accessKey);
}
