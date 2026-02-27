package com.translation.controller;

import com.translation.common.result.Result;
import com.translation.dto.request.ApiKeyRequest;
import com.translation.dto.request.LoginRequest;
import com.translation.dto.request.RegisterRequest;
import com.translation.dto.response.LoginResponse;
import com.translation.dto.response.UserInfoResponse;
import com.translation.service.UserService;
import com.translation.util.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 用户控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "用户注册、登录、API密钥管理")
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "注册新用户账号")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        userService.register(request);
        return Result.success();
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "登录获取Token")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = userService.login(request);
        return Result.success(response);
    }

    @PutMapping("/api-key")
    @Operation(summary = "更新API密钥", description = "设置或更新Deepseek API密钥")
    public Result<Void> updateApiKey(@Valid @RequestBody ApiKeyRequest request) {
        Long userId = UserContext.getUserId();
        userService.updateApiKey(userId, request);
        return Result.success();
    }

    @GetMapping("/info")
    @Operation(summary = "获取用户信息", description = "获取当前登录用户的信息")
    public Result<UserInfoResponse> getUserInfo() {
        Long userId = UserContext.getUserId();
        UserInfoResponse response = userService.getUserInfo(userId);
        return Result.success(response);
    }
}
