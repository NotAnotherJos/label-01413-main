package com.translation.service.impl;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.translation.common.exception.BusinessException;
import com.translation.common.result.ResultCode;
import com.translation.dto.request.ApiKeyRequest;
import com.translation.dto.request.LoginRequest;
import com.translation.dto.request.RegisterRequest;
import com.translation.dto.response.LoginResponse;
import com.translation.dto.response.UserInfoResponse;
import com.translation.entity.User;
import com.translation.mapper.UserMapper;
import com.translation.service.UserService;
import com.translation.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 用户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // API密钥加密密钥（32字节，符合AES-256要求）
    private static final String API_KEY_SECRET = "TranslationApiKeySecret2024!@#$%";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest request) {
        log.info("用户注册: username={}", request.getUsername());

        // 检查用户名是否已存在
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, request.getUsername());
        if (userMapper.selectCount(queryWrapper) > 0) {
            throw new BusinessException(ResultCode.USER_ALREADY_EXIST);
        }

        // 创建用户
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname()) 
                ? request.getNickname() : request.getUsername());
        user.setStatus(1);

        userMapper.insert(user);
        log.info("用户注册成功: userId={}, username={}", user.getId(), user.getUsername());
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        log.info("用户登录: username={}", request.getUsername());

        // 查找用户
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, request.getUsername());
        User user = userMapper.selectOne(queryWrapper);

        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        // 验证密码
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        // 检查用户状态
        if (user.getStatus() != 1) {
            throw new BusinessException("用户已被禁用");
        }

        // 生成Token
        String token = jwtUtil.generateToken(user.getId(), user.getUsername());

        log.info("用户登录成功: userId={}, username={}", user.getId(), user.getUsername());

        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .hasApiKey(StringUtils.hasText(user.getApiKey()))
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateApiKey(Long userId, ApiKeyRequest request) {
        log.info("更新API密钥: userId={}", userId);

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        // 加密存储API密钥
        String encryptedApiKey = SecureUtil.aes(API_KEY_SECRET.getBytes())
                .encryptHex(request.getApiKey());
        
        user.setApiKey(encryptedApiKey);
        userMapper.updateById(user);

        log.info("API密钥更新成功: userId={}", userId);
    }

    @Override
    public UserInfoResponse getUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        String maskedApiKey = null;
        if (StringUtils.hasText(user.getApiKey())) {
            // 解密后脱敏显示
            try {
                String decrypted = SecureUtil.aes(API_KEY_SECRET.getBytes())
                        .decryptStr(user.getApiKey());
                if (decrypted.length() > 8) {
                    maskedApiKey = decrypted.substring(0, 4) + "****" 
                            + decrypted.substring(decrypted.length() - 4);
                } else {
                    maskedApiKey = "****";
                }
            } catch (Exception e) {
                maskedApiKey = "****";
            }
        }

        return UserInfoResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .hasApiKey(StringUtils.hasText(user.getApiKey()))
                .maskedApiKey(maskedApiKey)
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Override
    public String getApiKey(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || !StringUtils.hasText(user.getApiKey())) {
            return null;
        }

        try {
            return SecureUtil.aes(API_KEY_SECRET.getBytes())
                    .decryptStr(user.getApiKey());
        } catch (Exception e) {
            log.error("API密钥解密失败: userId={}", userId, e);
            return null;
        }
    }
}
