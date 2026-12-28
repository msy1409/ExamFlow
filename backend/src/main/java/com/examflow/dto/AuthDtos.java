package com.examflow.dto;

import com.examflow.entity.UserEntity;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "用户名不能为空") @Pattern(regexp = "^[a-zA-Z0-9_]{3,30}$", message = "用户名须为 3-30 位字母、数字或下划线")
                    String username,
            @NotBlank(message = "密码不能为空") @Size(min = 8, max = 72, message = "密码长度须为 8-72 位") String password,
            @NotBlank(message = "姓名不能为空") @Size(max = 80, message = "姓名不能超过 80 个字符") String realName,
            @Email(message = "邮箱格式不正确") @Size(max = 120, message = "邮箱不能超过 120 个字符") String email) {}

    public record LoginRequest(
            @NotBlank(message = "用户名不能为空") String username, @NotBlank(message = "密码不能为空") String password) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "姓名不能为空") @Size(max = 80, message = "姓名不能超过 80 个字符") String realName,
            @Email(message = "邮箱格式不正确") @Size(max = 120, message = "邮箱不能超过 120 个字符") String email) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "原密码不能为空") String oldPassword,
            @NotBlank(message = "新密码不能为空") @Size(min = 8, max = 72, message = "新密码长度须为 8-72 位") String newPassword) {}

    public record UserView(
            Long id,
            String username,
            String realName,
            String email,
            String role,
            boolean enabled,
            java.time.LocalDateTime createdAt) {
        public static UserView from(UserEntity user) {
            return new UserView(
                    user.getId(),
                    user.getUsername(),
                    user.getRealName(),
                    user.getEmail(),
                    user.getRole(),
                    Boolean.TRUE.equals(user.getEnabled()),
                    user.getCreatedAt());
        }
    }

    public record LoginResponse(String token, UserView user) {}
}
