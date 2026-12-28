package com.examflow.config;

import com.examflow.common.BusinessException;
import com.examflow.common.ErrorCode;
import com.examflow.entity.UserEntity;
import com.examflow.mapper.UserMapper;
import com.examflow.security.AuthContext;
import com.examflow.security.AuthUser;
import com.examflow.security.JwtService;
import com.examflow.security.RequireRole;
import com.examflow.security.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public AuthInterceptor(JwtService jwtService, UserMapper userMapper) {
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "请先登录");
        }
        Long userId = jwtService.parseUserId(authorization.substring(7).trim());
        UserEntity user = userMapper.selectById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不存在或已停用");
        }
        Role role = Role.valueOf(user.getRole());
        AuthUser authUser = new AuthUser(user.getId(), user.getUsername(), user.getRealName(), role);
        AuthContext.set(authUser);
        if (handler instanceof HandlerMethod method) {
            RequireRole required = method.getMethodAnnotation(RequireRole.class);
            if (required == null) {
                required = method.getBeanType().getAnnotation(RequireRole.class);
            }
            if (required != null && Arrays.stream(required.value()).noneMatch(role::equals)) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "当前角色无权执行此操作");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }
}
