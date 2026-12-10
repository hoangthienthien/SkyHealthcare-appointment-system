package net.codejava.medical.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;


import java.security.Key;
import java.util.*;
import java.util.function.Function;

@Service
public class JwtService {
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Long expiration;

    // Tạo TOKEN

    /*
    Tạo JWT Token từ thông tin UserDetails.
    Token sẽ chứa: username + toàn bộ authorities (roles + permissions)
    */
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();

        //Nhúng authorities vào token -> Filer không cần query DB
        List<String> authorities = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        claims.put("authorities", authorities);

        return createToken(claims, userDetails.getUsername());
    }

    private String createToken(Map<String, Object> claims, String subject) {
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Tạo signing key từ chuỗi secret (Base64 encoded).
     * HMAC-SHA256 yêu cầu key tối thiểu 256 bits (32 bytes).
     */
    private Key getSigningKey() {
        byte[] keyBytes = Base64.getDecoder().decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // ===== GIẢI MÃ TOKEN =====
    /**
     * Đọc và giải mã toàn bộ Payload (Claims) từ token.
     * Nếu chữ ký không khớp → ném SignatureException.
     * Nếu token hết hạn → ném ExpiredJwtException.
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Hàm generic: Lấy 1 giá trị cụ thể từ Claims.
     * Function<Claims, T> là Functional Interface nhận Claims, trả về kiểu T.
     */

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    // Lấy username từ token
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    // ===== KIỂM TRA TOKEN =====
    public Boolean isTokenExpired(String token) {
        Date expiration = extractAllClaims(token).getExpiration();
        return expiration.before(new Date());
    }
    public Boolean validateToken(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }
    /**
     * Trích xuất danh sách authorities từ JWT Token.
     * Dùng trong JwtAuthenticationFilter để set quyền mà KHÔNG cần query DB.
     */
    public List<String> extractAuthorities(String token) {
        Claims claims = extractAllClaims(token);
        List<?> rawList = claims.get("authorities", List.class);
        if (rawList == null) {
            return List.of();
        }
        return rawList.stream()
                .map(Object::toString)
                .toList();
    }
}
