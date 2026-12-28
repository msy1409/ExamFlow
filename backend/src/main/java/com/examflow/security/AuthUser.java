package com.examflow.security;

public record AuthUser(Long id, String username, String realName, Role role) {}
