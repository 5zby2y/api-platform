package com.zby.api.user.rpc;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.dto.UserDTO;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.user.entity.User;
import com.zby.api.user.mapper.UserMapper;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.BeanUtils;

@DubboService
public class UserRpcServiceImpl
        implements UserRpcService {

    private final UserMapper userMapper;

    public UserRpcServiceImpl(
            UserMapper userMapper
    ) {
        this.userMapper = userMapper;
    }

    @Override
    public UserDTO getUserById(
            Long userId
    ) {

        User user =
                userMapper.selectById(userId);

        return convert(user);
    }

    @Override
    public UserDTO getUserByAccessKey(
            String accessKey
    ) {

        User user =
                userMapper.selectOne(
                        new LambdaQueryWrapper<User>()
                                .eq(
                                        User::getAccessKey,
                                        accessKey
                                )
                                .eq(
                                        User::getStatus,
                                        1
                                )
                );

        return convert(user);
    }

    @Override
    public UserAuthDTO getUserAuthByAccessKey(
            String accessKey
    ) {

        User user =
                userMapper.selectOne(
                        new LambdaQueryWrapper<User>()
                                .eq(
                                        User::getAccessKey,
                                        accessKey
                                )
                                .eq(
                                        User::getStatus,
                                        1
                                )
                );

        if (user == null) {
            return null;
        }

        UserAuthDTO dto = new UserAuthDTO();
        BeanUtils.copyProperties(user, dto);
        return dto;
    }

    @Override
    public boolean validateAccessKey(
            String accessKey
    ) {

        return getUserByAccessKey(accessKey)
                != null;
    }

    private UserDTO convert(User user) {

        if (user == null) {
            return null;
        }

        UserDTO dto =
                new UserDTO();

        BeanUtils.copyProperties(
                user,
                dto
        );

        return dto;
    }
}