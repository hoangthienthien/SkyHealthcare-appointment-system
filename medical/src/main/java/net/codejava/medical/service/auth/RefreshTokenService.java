package net.codejava.medical.service.auth;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.entity.auth.RefreshToken;
import net.codejava.medical.entity.auth.User;
import net.codejava.medical.exception.AppException;
import net.codejava.medical.exception.ErrorCode;
import net.codejava.medical.repository.auth.RefreshTokenRepository;
import net.codejava.medical.repository.auth.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    @Value("${jwt.refresh-expiration}")
    private Long refreshExpiration;

    /**
     * Tạo Refresh Token mới cho User.
     * Token = UUID ngẫu nhiên, hạn 7 ngày (từ config).
     * Chỉ lưu SHA-256 hash trong DB; trả token gốc cho client.
     */

    public String createRefreshToken(String username) {
        //1. Tìm User
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        //2. Tạo RefreshToken bằng Builder pattern
        String token = UUID.randomUUID().toString();
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(hashToken(token))
                .expiryDate(Instant.now().plusMillis(refreshExpiration))
                .build();
        //3. Lưu vào DB
        refreshTokenRepository.save(refreshToken);
        return token;
    }
    /**
     * Xác minh Refresh Token:
     * - Tìm trong DB
     * - Kiểm tra hết hạn
     * - Nếu hết hạn → xóa khỏi DB → ném lỗi
     */
    public RefreshToken verifyRefreshToken(String token) {
        // 1. Tìm token trong DB
        if (token == null || token.isBlank()) {
            throw new AppException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hashToken(token))
                .orElseThrow(() -> new AppException(ErrorCode.REFRESH_TOKEN_NOT_FOUND));
        // 2. Kiểm tra hết hạn
        if (!refreshToken.getExpiryDate().isAfter(Instant.now())) {
            refreshTokenRepository.delete(refreshToken);
            throw new AppException(ErrorCode.REFRESH_TOKEN_EXPIRED);
        }
        return refreshToken;
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
    // Xóa tất cả RefreshToken của user (dùng khi logout)
    @Transactional
    public void deleteByUserId(Long userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }
    // Xóa tất cả Refresh Token theo username (dùng khi Logout)
    @Transactional
    public void deleteByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        refreshTokenRepository.deleteByUserId(user.getId());
    }
}
