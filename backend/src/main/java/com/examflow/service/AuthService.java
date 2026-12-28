package com.examflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.examflow.common.BusinessException;
import com.examflow.common.ErrorCode;
import com.examflow.dto.AuthDtos.ChangePasswordRequest;
import com.examflow.dto.AuthDtos.LoginRequest;
import com.examflow.dto.AuthDtos.LoginResponse;
import com.examflow.dto.AuthDtos.RegisterRequest;
import com.examflow.dto.AuthDtos.UpdateProfileRequest;
import com.examflow.dto.AuthDtos.UserView;
import com.examflow.entity.UserEntity;
import com.examflow.mapper.UserMapper;
import com.examflow.security.AuthContext;
import com.examflow.security.AuthUser;
import com.examflow.security.JwtService;
import com.examflow.security.Role;
import java.time.LocalDateTime;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AuthService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserView register(RegisterRequest request) {
        if (findByUsername(request.username()) != null) {
            throw BusinessException.conflict("用户名已被使用");
        }
        if (StringUtils.hasText(request.email())) {
            Long emailCount = userMapper.selectCount(new LambdaQueryWrapper<UserEntity>()
                    .eq(UserEntity::getEmail, request.email().trim()));
            if (emailCount > 0) {
                throw BusinessException.conflict("邮箱已被使用");
            }
        }
        UserEntity user = new UserEntity();
        user.setUsername(request.username().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName().trim());
        user.setEmail(normalizeEmail(request.email()));
        user.setRole(Role.STUDENT.name());
        user.setEnabled(true);
        userMapper.insert(user);
        return UserView.from(userMapper.selectById(user.getId()));
    }

    public LoginResponse login(LoginRequest request) {
        UserEntity user = findByUsername(request.username().trim());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已停用");
        }
        String token = jwtService.create(user.getId(), Role.valueOf(user.getRole()));
        return new LoginResponse(token, UserView.from(user));
    }

    public UserView currentUser() {
        UserEntity user = requireCurrent();
        return UserView.from(user);
    }

    @Transactional
    public UserView updateProfile(UpdateProfileRequest request) {
        AuthUser auth = AuthContext.get();
        UserEntity user = requireCurrent();
        if (StringUtils.hasText(request.email())) {
            Long count = userMapper.selectCount(new LambdaQueryWrapper<UserEntity>()
                    .eq(UserEntity::getEmail, request.email().trim())
                    .ne(UserEntity::getId, auth.id()));
            if (count > 0) {
                throw BusinessException.conflict("邮箱已被使用");
            }
        }
        user.setRealName(request.realName().trim());
        user.setEmail(normalizeEmail(request.email()));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return UserView.from(userMapper.selectById(user.getId()));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        UserEntity user = requireCurrent();
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("原密码错误");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    private UserEntity requireCurrent() {
        UserEntity user = userMapper.selectById(AuthContext.get().id());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不可用");
        }
        return user;
    }

    private UserEntity findByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getUsername, username)
                .last("LIMIT 1"));
    }

    private String normalizeEmail(String email) {
        return StringUtils.hasText(email) ? email.trim() : null;
    }
}
