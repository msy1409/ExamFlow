package com.examflow.dto;

import com.examflow.security.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class UserAdminDtos {
    private UserAdminDtos() {}

    public record CreateUserRequest(
            @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_]{3,30}$") String username,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 80) String realName,
            @Size(max = 120) String email,
            @NotNull Role role) {}

    public record UpdateUserRequest(@NotNull Role role, @NotNull Boolean enabled) {}
}
