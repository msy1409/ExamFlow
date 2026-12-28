package com.examflow.controller;

import com.examflow.common.ApiResponse;
import com.examflow.common.PageResult;
import com.examflow.dto.AuthDtos.UserView;
import com.examflow.dto.UserAdminDtos.CreateUserRequest;
import com.examflow.dto.UserAdminDtos.UpdateUserRequest;
import com.examflow.security.RequireRole;
import com.examflow.security.Role;
import com.examflow.service.UserAdminService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequireRole(Role.ADMIN)
public class UserAdminController {
    private final UserAdminService service;

    public UserAdminController(UserAdminService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询用户")
    public ApiResponse<PageResult<UserView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(service.list(keyword, role, enabled, page, size));
    }

    @PostMapping
    @Operation(summary = "创建用户")
    public ApiResponse<UserView> create(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改用户角色和启用状态")
    public ApiResponse<UserView> update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }
}
