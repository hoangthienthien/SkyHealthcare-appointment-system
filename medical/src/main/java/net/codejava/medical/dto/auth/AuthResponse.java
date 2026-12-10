package net.codejava.medical.dto.auth;

public record AuthResponse(
        String accessToken,
        String refreshToken
) {
}
