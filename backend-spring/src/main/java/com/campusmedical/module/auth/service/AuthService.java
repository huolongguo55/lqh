package com.campusmedical.module.auth.service;

import com.campusmedical.common.exception.AuthenticationException;
import com.campusmedical.infrastructure.persistence.mysql.entity.UserEntity;
import com.campusmedical.infrastructure.persistence.mysql.repository.UserRepository;
import com.campusmedical.module.auth.dto.AuthDtos;
import com.campusmedical.security.JwtTokenProvider;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtTokenProvider jwtTokenProvider
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional(readOnly = true)
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        // 登录错误统一返回“邮箱或密码错误”，避免泄露账号是否存在。
        UserEntity user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new AuthenticationException("邮箱或密码错误", fieldDetail("email")));

        if (!passwordEncoder.matches(request.getPassword(), user.getHashedPassword())) {
            throw new AuthenticationException("邮箱或密码错误", fieldDetail("password"));
        }
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new AuthenticationException("该账户已被禁用，请联系管理员");
        }

        // 登录成功后同时签发短期 access token 和长期 refresh token，前端用 refresh token 静默续期。
        AuthDtos.LoginResponse response = new AuthDtos.LoginResponse();
        response.setAccessToken(jwtTokenProvider.generateAccessToken(user.getId()));
        response.setRefreshToken(jwtTokenProvider.generateRefreshToken(user.getId(), false));
        response.setTokenType("bearer");
        response.setExpiresIn(jwtTokenProvider.getAccessTokenExpiresInSeconds());
        response.setUser(toUserInfo(user));
        return response;
    }

    @Transactional(readOnly = true)
    public AuthDtos.RefreshTokenResponse refresh(String refreshToken) {
        // 刷新接口只接受 refresh 类型令牌，禁止拿 access token 换新令牌。
        if (refreshToken == null || refreshToken.trim().isEmpty()) {
            throw new AuthenticationException("刷新令牌无效或已过期");
        }

        Long userId = parseRefreshTokenUserId(refreshToken);
        String tokenType;
        try {
            tokenType = jwtTokenProvider.parse(refreshToken).getTokenType();
        } catch (Exception exception) {
            throw new AuthenticationException("刷新令牌无效或已过期");
        }

        if (!"refresh".equals(tokenType)) {
            throw new AuthenticationException("刷新令牌无效或已过期");
        }

        UserEntity user = userRepository.findById(userId)
            .orElseThrow(() -> new AuthenticationException("用户不存在或已被禁用"));
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new AuthenticationException("用户不存在或已被禁用");
        }

        // 每次刷新都会轮换 refresh token，降低旧令牌长期泄露后的风险。
        AuthDtos.RefreshTokenResponse response = new AuthDtos.RefreshTokenResponse();
        response.setAccessToken(jwtTokenProvider.generateAccessToken(user.getId()));
        response.setRefreshToken(jwtTokenProvider.generateRefreshToken(user.getId(), true));
        response.setTokenType("bearer");
        response.setExpiresIn(jwtTokenProvider.getAccessTokenExpiresInSeconds());
        return response;
    }

    @Transactional(readOnly = true)
    public Long parseRefreshTokenUserId(String refreshToken) {
        try {
            return jwtTokenProvider.parse(refreshToken).getUserId();
        } catch (Exception exception) {
            throw new AuthenticationException("刷新令牌无效或已过期");
        }
    }

    public AuthDtos.UserInfo toUserInfo(UserEntity user) {
        // 只返回前端会展示或用于权限判断的字段，不暴露密码哈希等敏感信息。
        AuthDtos.UserInfo userInfo = new AuthDtos.UserInfo();
        userInfo.setId(user.getId());
        userInfo.setUsername(user.getUsername());
        userInfo.setEmail(user.getEmail());
        userInfo.setRole(user.getRole());
        userInfo.setFullName(user.getFullName());
        userInfo.setPhone(user.getPhone());
        userInfo.setStudentId(user.getStudentId());
        userInfo.setIsActive(user.getIsActive());
        userInfo.setCreatedAt(user.getCreatedAt());
        return userInfo;
    }

    private Map<String, Object> fieldDetail(String field) {
        Map<String, Object> details = new LinkedHashMap<String, Object>();
        details.put("field", field);
        return details;
    }
}
