package com.zby.api.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.api.user.entity.User;

public interface UserService
        extends IService<User> {

    User register(
            String username,
            String password
    );

    User login(
            String username,
            String password
    );
}