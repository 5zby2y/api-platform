package com.zby.api.user.controller;

import com.zby.api.common.common.BaseResponse;
import com.zby.api.common.dto.UserDTO;
import com.zby.api.user.entity.User;
import com.zby.api.user.model.UserLoginRequest;
import com.zby.api.user.model.UserRegisterRequest;
import com.zby.api.user.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(
            UserService userService
    ) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public BaseResponse<UserDTO> register(
            @Valid
            @RequestBody
            UserRegisterRequest request
    ) {

        User user =
                userService.register(
                        request.getUsername(),
                        request.getPassword()
                );

        return BaseResponse.success(
                convert(user)
        );
    }

    @PostMapping("/login")
    public BaseResponse<UserDTO> login(
            @Valid
            @RequestBody
            UserLoginRequest request
    ) {

        User user =
                userService.login(
                        request.getUsername(),
                        request.getPassword()
                );

        return BaseResponse.success(
                convert(user)
        );
    }

    private UserDTO convert(User user) {

        UserDTO dto =
                new UserDTO();

        BeanUtils.copyProperties(
                user,
                dto
        );

        return dto;
    }
}