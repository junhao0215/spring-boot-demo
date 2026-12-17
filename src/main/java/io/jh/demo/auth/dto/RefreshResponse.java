package io.jh.demo.auth.dto;

import java.time.Instant;

public record RefreshResponse(String accessToken, String tokenType, Instant expiresAt) {
}
