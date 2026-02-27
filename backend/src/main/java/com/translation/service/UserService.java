package com.translation.service;

import com.translation.dto.request.ApiKeyRequest;
import com.translation.dto.request.LoginRequest;
import com.translation.dto.request.RegisterRequest;
import com.translation.dto.response.LoginResponse;
import com.translation.dto.response.UserInfoResponse;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 用户注册
     */
    void register(RegisterRequest request);

    /**
     * 用户登录
     */
    LoginResponse login(LoginRequest request);

    /**
     * 更新API密钥
     */
    void updateApiKey(Long userId, ApiKeyRequest request);

    /**
     * 获取用户信息
     */
    UserInfoResponse getUserInfo(Long userId);

    /**
     * 获取用户的API密钥（解密后）
     */
    String getApiKey(Long userId);
}
