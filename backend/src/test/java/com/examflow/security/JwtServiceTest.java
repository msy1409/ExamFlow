package com.examflow.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SECRET = "unit-test-secret-at-least-thirty-two-bytes-long";

    @Test
    void signsAndVerifiesUserId() {
        JwtService service = new JwtService(SECRET, 10);
        String token = service.create(42L, Role.TEACHER);
        assertEquals(42L, service.parseUserId(token));
    }

    @Test
    void rejectsTamperedToken() {
        JwtService service = new JwtService(SECRET, 10);
        String token = service.create(42L, Role.STUDENT);
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThrows(RuntimeException.class, () -> service.parseUserId(tampered));
    }

    @Test
    void refusesShortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 10));
    }
}
