package com.zby.api.user.controller;

import com.zby.api.common.common.BaseResponse;
import com.zby.api.common.constant.GatewayConstants;
import com.zby.api.common.dto.UserDTO;
import com.zby.api.common.dto.UserKeysVO;
import com.zby.api.common.dto.UserLoginVO;
import com.zby.api.common.utils.JwtUtils;
import com.zby.api.user.entity.User;
import com.zby.api.user.model.UserLoginRequest;
import com.zby.api.user.model.UserRegisterRequest;
import com.zby.api.user.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    @Value("${api.jwt.secret:api-platform-default-jwt-secret-2026}")
    private String jwtSecret;

    @Value("${api.jwt.expire-seconds:86400}")
    private long jwtExpireSeconds;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public BaseResponse<UserDTO> register(@Valid @RequestBody UserRegisterRequest request) {
        User user = userService.register(request.getUsername(), request.getPassword());
        return BaseResponse.success(convert(user));
    }

    @PostMapping("/login")
    public BaseResponse<UserLoginVO> login(@Valid @RequestBody UserLoginRequest request) {
        User user = userService.login(request.getUsername(), request.getPassword());
        String role = user.getRole() == null ? GatewayConstants.ROLE_USER : user.getRole();
        String token = JwtUtils.generateToken(user.getId(), user.getUsername(), role, jwtSecret, jwtExpireSeconds);
        return BaseResponse.success(new UserLoginVO(token, convert(user)));
    }

    @GetMapping("/me")
    public BaseResponse<UserDTO> me(@RequestHeader(GatewayConstants.HEADER_USER_ID) Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            return BaseResponse.error(404, "用户不存在");
        }
        return BaseResponse.success(convert(user));
    }

    /**
     * 仅登录本人可查看自己的 AccessKey 与 SecretKey
     */
    @GetMapping("/keys")
    public BaseResponse<UserKeysVO> keys(@RequestHeader(GatewayConstants.HEADER_USER_ID) Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            return BaseResponse.error(404, "用户不存在");
        }
        return BaseResponse.success(new UserKeysVO(user.getAccessKey(), user.getSecretKey()));
    }

    private UserDTO convert(User user) {
        UserDTO dto = new UserDTO();
        BeanUtils.copyProperties(user, dto);
        return dto;
    }
}
