package net.codejava.medical.repository.auth;

import net.codejava.medical.entity.auth.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.Optional;
@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    // Tìm RefreshToken bằng SHA-256 hash của token client gửi lên.
    @EntityGraph(attributePaths = {"user", "user.roles", "user.roles.permissions"})
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // xóa tất cả RefreshToken của 1 User (dùng khi logout)
    void deleteByUserId(Long userId);
}
