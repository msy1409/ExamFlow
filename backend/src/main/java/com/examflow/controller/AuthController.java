package com.examflow.controller;

import com.examflow.common.ApiResponse;
import com.examflow.dto.AuthDtos.ChangePasswordRequest;
import com.examflow.dto.AuthDtos.LoginRequest;
import com.examflow.dto.AuthDtos.LoginResponse;
import com.examflow.dto.AuthDtos.RegisterRequest;
import com.examflow.dto.AuthDtos.UpdateProfileRequest;
import com.examflow.dto.AuthDtos.UserView;
import com.examflow.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "注册学生账号")
    public ApiResponse<UserView> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "登录并获取 JWT")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前用户")
    public ApiResponse<UserView> me() {
        return ApiResponse.ok(authService.currentUser());
    }

    @PutMapping("/me")
    @Operation(summary = "修改当前用户资料")
    public ApiResponse<UserView> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(authService.updateProfile(request));
    }

    @PutMapping("/password")
    @Operation(summary = "修改当前用户密码")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return ApiResponse.ok();
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录（客户端应删除 JWT）")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok();
    }
}
