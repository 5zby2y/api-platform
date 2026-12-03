package com.zby.api.user.rpc;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.dto.UserDTO;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.user.entity.User;
import com.zby.api.user.mapper.UserMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * 纯粹的用户 RPC 业务实现（不绑定任何 RPC 框架注解，由 UserRpcConfig 按配置选择 Dubbo 或自研 RPC 暴露）
 */
@Service("userRpcBizService")
public class UserRpcServiceImpl implements UserRpcService {

    private final UserMapper userMapper;

    public UserRpcServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public UserDTO getUserById(Long userId) {
        return convert(userMapper.selectById(userId));
    }

    @Override
    public UserDTO getUserByAccessKey(String accessKey) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getAccessKey, accessKey).eq(User::getStatus, 1));
        return convert(user);
    }

    @Override
    public UserAuthDTO getUserAuthByAccessKey(String accessKey) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getAccessKey, accessKey).eq(User::getStatus, 1));
        return convertAuth(user);
    }

    @Override
    public UserAuthDTO getUserAuthById(Long userId) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getId, userId).eq(User::getStatus, 1));
        return convertAuth(user);
    }

    @Override
    public boolean validateAccessKey(String accessKey) {
        return getUserByAccessKey(accessKey) != null;
    }

    private UserDTO convert(User user) {
        if (user == null) {
            return null;
        }
        UserDTO dto = new UserDTO();
        BeanUtils.copyProperties(user, dto);
        return dto;
    }

    private UserAuthDTO convertAuth(User user) {
        if (user == null) {
            return null;
        }
        UserAuthDTO dto = new UserAuthDTO();
        BeanUtils.copyProperties(user, dto);
        return dto;
    }
}
