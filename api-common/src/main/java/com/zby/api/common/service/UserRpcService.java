package com.zby.api.common.service;

import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.dto.UserDTO;

public interface UserRpcService {

    UserDTO getUserById(Long userId);

    UserDTO getUserByAccessKey(String accessKey);

    /**
     * 内部鉴权专用：按 AccessKey 查询启用状态用户及其 SecretKey
     */
    UserAuthDTO getUserAuthByAccessKey(String accessKey);

    boolean validateAccessKey(String accessKey);
}