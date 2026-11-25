package com.zby.api.common.service;

import com.zby.api.common.dto.UserDTO;

public interface UserRpcService {

    UserDTO getUserById(Long userId);

    UserDTO getUserByAccessKey(String accessKey);

    boolean validateAccessKey(String accessKey);
}