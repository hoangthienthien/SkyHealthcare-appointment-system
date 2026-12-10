package net.codejava.medical.controller.auth;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.codejava.medical.common.ApiResponse;
import net.codejava.medical.common.BaseController;
import net.codejava.medical.dto.auth.AuthResponse;
import net.codejava.medical.dto.auth.LoginRequest;
import net.codejava.medical.dto.auth.RefreshTokenRequest;
import net.codejava.medical.entity.auth.RefreshToken;
import net.codejava.medical.entity.auth.User;
import net.codejava.medical.security.jwt.JwtService;
import net.codejava.medical.service.auth.RefreshTokenService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class AuthController extends BaseController {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    // ========================
    // 1. ĐĂNG NHẬP (Login)
    // ========================
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest loginRequest) {
        // Bước 1: Xác thực username + password
        // AuthenticationManager sẽ gọi CustomUserDetailsService.loadUserByUsername()
        // rồi so sánh password bằng BCryptPasswordEncoder
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.username(),
                        loginRequest.password()
                )
        );
        // Bước 2: Lấy UserDetails từ kết quả xác thực
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        // Bước 3: Tạo Access Token (JWT, ngắn hạn 1h)
        String accessToken = jwtService.generateToken(userDetails);
        // Bước 4: Tạo Refresh Token → lưu vào DB (dài hạn 7 ngày)
        String refreshToken = refreshTokenService.createRefreshToken(
                userDetails.getUsername());
        AuthResponse authResponse = new AuthResponse(accessToken, refreshToken);
        return ResponseEntity.ok(ApiResponse.success(authResponse));
    }
    // ========================
    // 2. LÀM MỚI TOKEN (Refresh)
    // ========================
    @PostMapping("/refresh-token")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @RequestBody RefreshTokenRequest request) {
        // Bước 1: Xác minh refresh token (tìm trong DB + kiểm tra hết hạn)
        RefreshToken refreshToken = refreshTokenService.verifyRefreshToken(
                request.refreshToken());
        // Bước 2: Lấy User từ Refresh Token
        User user = refreshToken.getUser();
        // Bước 3: Tạo Access Token MỚI từ thông tin User
        String newAccessToken = jwtService.generateToken(user);
        // Bước 4: Trả về Access Token mới + giữ nguyên Refresh Token cũ
        AuthResponse authResponse = new AuthResponse(newAccessToken, request.refreshToken());
        return ResponseEntity.ok(ApiResponse.success(authResponse));
    }
    // ========================
    // 3. ĐĂNG XUẤT (Logout)
    // ========================
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<String>> logout() {
        // Bước 1: Lấy username từ SecurityContext
        // (Được nạp bởi JwtAuthenticationFilter khi giải mã JWT)
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        // Bước 2: Xóa TẤT CẢ Refresh Token của User này khỏi DB
        refreshTokenService.deleteByUsername(username);
        // Bước 3: Trả về thành công
        return ResponseEntity.ok(ApiResponse.success("Đăng xuất thành công!"));
    }

}
