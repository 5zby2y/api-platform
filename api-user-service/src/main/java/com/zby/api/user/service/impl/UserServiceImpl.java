package com.zby.api.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.api.user.entity.User;
import com.zby.api.user.mapper.UserMapper;
import com.zby.api.user.service.UserService;
import com.zby.api.user.utils.KeyUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl
        extends ServiceImpl<UserMapper, User>
        implements UserService {

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    @Override
    public User register(
            String username,
            String password
    ) {

        Long count = baseMapper.selectCount(
                new LambdaQueryWrapper<User>()
                        .eq(
                                User::getUsername,
                                username
                        )
        );

        if (count > 0) {

            throw new RuntimeException(
                    "用户名已经存在"
            );
        }

        User user = new User();

        user.setUsername(username);

        user.setPassword(
                passwordEncoder.encode(password)
        );

        user.setAccessKey(
                KeyUtils.generateAccessKey()
        );

        user.setSecretKey(
                KeyUtils.generateSecretKey()
        );

        user.setStatus(1);

        baseMapper.insert(user);

        return user;
    }

    @Override
    public User login(
            String username,
            String password
    ) {

        User user =
                baseMapper.selectOne(
                        new LambdaQueryWrapper<User>()
                                .eq(
                                        User::getUsername,
                                        username
                                )
                );

        if (user == null) {

            throw new RuntimeException(
                    "用户名不存在"
            );
        }

        if (!passwordEncoder.matches(
                password,
                user.getPassword()
        )) {

            throw new RuntimeException(
                    "密码错误"
            );
        }

        if (user.getStatus() == 0) {

            throw new RuntimeException(
                    "账号已经被禁用"
            );
        }

        return user;
    }
}