package com.examflow.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.examflow.common.ApiResponse;
import com.examflow.entity.UserEntity;
import com.examflow.mapper.UserMapper;
import com.examflow.security.RequireRole;
import com.examflow.security.Role;
import com.examflow.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final DashboardService dashboardService;
    private final UserMapper userMapper;

    public DashboardController(DashboardService dashboardService, UserMapper userMapper) {
        this.dashboardService = dashboardService;
        this.userMapper = userMapper;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "当前角色数据仪表盘（全部来自真实数据库）")
    public ApiResponse<Map<String, Object>> dashboard() {
        return ApiResponse.ok(dashboardService.dashboard());
    }

    @GetMapping("/student-directory")
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "获取可用于指定参加人的启用学生")
    public ApiResponse<List<Map<String, Object>>> students() {
        List<Map<String, Object>> records = userMapper
                .selectList(new LambdaQueryWrapper<UserEntity>()
                        .eq(UserEntity::getRole, "STUDENT")
                        .eq(UserEntity::getEnabled, true)
                        .orderByAsc(UserEntity::getUsername))
                .stream()
                .map(user -> Map.<String, Object>of(
                        "id", user.getId(), "username", user.getUsername(), "realName", user.getRealName()))
                .toList();
        return ApiResponse.ok(records);
    }
}
