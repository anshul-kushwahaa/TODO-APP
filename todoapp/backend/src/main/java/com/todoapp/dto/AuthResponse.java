package com.todoapp.dto;

import java.time.Instant;

public record AuthResponse(String token, String username, Instant expiresAt) {
}
