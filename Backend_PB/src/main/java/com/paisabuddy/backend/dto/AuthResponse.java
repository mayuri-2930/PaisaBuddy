package com.paisabuddy.backend.dto;

public record AuthResponse(String token, UserResponse user) {
}
