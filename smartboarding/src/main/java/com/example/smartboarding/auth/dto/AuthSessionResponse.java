package com.example.smartboarding.auth.dto;

public record AuthSessionResponse(String token, String refreshToken, UserResponse user) {
}
