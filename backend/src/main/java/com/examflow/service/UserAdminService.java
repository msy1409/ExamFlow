package com.examflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.examflow.common.BusinessException;
import com.examflow.common.PageResult;
import com.examflow.dto.AuthDtos.UserView;
import com.examflow.dto.UserAdminDtos.CreateUserRequest;
import com.examflow.dto.UserAdminDtos.UpdateUserRequest;
import com.examflow.entity.UserEntity;
import com.examflow.mapper.UserMapper;
import com.examflow.security.AuthContext;
import java.time.LocalDateTime;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UserAdminService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserAdminService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public PageResult<UserView> list(String keyword, String role, Boolean enabled, long page, long size) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<UserEntity> query = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            query.and(q -> q.like(UserEntity::getUsername, value)
                    .or()
                    .like(UserEntity::getRealName, value)
                    .or()
                    .like(UserEntity::getEmail, value));
        }
        if (StringUtils.hasText(role)) {
            query.eq(UserEntity::getRole, role);
        }
        if (enabled != null) {
            query.eq(UserEntity::getEnabled, enabled);
        }
        long total = userMapper.selectCount(query);
        query.orderByDesc(UserEntity::getCreatedAt).last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        var records = userMapper.selectList(query).stream().map(UserView::from).toList();
        return new PageResult<>(records, total, safePage, safeSize);
    }

    @Transactional
    public UserView create(CreateUserRequest request) {
        LambdaQueryWrapper<UserEntity> duplicateQuery = new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getUsername, request.username().trim());
        if (StringUtils.hasText(request.email())) {
            duplicateQuery.or().eq(UserEntity::getEmail, request.email().trim());
        }
        Long existing = userMapper.selectCount(duplicateQuery);
        if (existing > 0) {
            throw BusinessException.conflict("用户名或邮箱已被使用");
        }
        UserEntity user = new UserEntity();
        user.setUsername(request.username().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName().trim());
        user.setEmail(StringUtils.hasText(request.email()) ? request.email().trim() : null);
        user.setRole(request.role().name());
        user.setEnabled(true);
        userMapper.insert(user);
        return UserView.from(userMapper.selectById(user.getId()));
    }

    @Transactional
    public UserView update(Long id, UpdateUserRequest request) {
        UserEntity user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        if (id.equals(AuthContext.get().id())
                && (!request.enabled() || !"ADMIN".equals(request.role().name()))) {
            throw BusinessException.badRequest("不能停用自己或移除自己的管理员角色");
        }
        user.setRole(request.role().name());
        user.setEnabled(request.enabled());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return UserView.from(userMapper.selectById(id));
    }
}
