package net.codejava.medical.security.jwt;

// Vai trò: Chặn MỌI HTTP request, lấy JWT từ header Authorization: Bearer <token>, giải mã và nạp quyền vào SecurityContext
// Điểm đặc biệt: Lấy authorities trực tiếp từ Token, KHÔNG query DB -> giảm latency đáng kể cho mỗi request

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.codejava.medical.common.ApiResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException
    {
        //1. Lấy header Authorization
        final String authHeader  = request.getHeader("Authorization");
        //2. Nếu không có Header hoặc không bắt đầu bằng "Bearer " -> bỏ qua
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        //3. Cắt bỏ "Bearer " (7 ký tự) để lấy JWT thuần
        final String jwt = authHeader.substring(7);

        try{
            final String username = jwtService.extractUsername(jwt);
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                //4. Kiểm tra token hết hạn chưa
                if (!jwtService.isTokenExpired(jwt)){
                    //5. Lấy authorities TRỰC TIẾP từ JWT (Không query DB)
                    List<SimpleGrantedAuthority> authorities = jwtService.extractAuthorities(jwt)
                            .stream()
                            .map(SimpleGrantedAuthority::new)
                            .toList();
                    //6. Tạo Authentication Token và nạp vào SecurityContext
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(username, null, authorities);
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        }catch (io.jsonwebtoken.ExpiredJwtException e) {
            log.warn("JWT Token đã hết hạn: {}", e.getMessage());
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                    9001, "Token đã hết hạn. Vui lòng đăng nhập lại.");
            return;
        } catch (io.jsonwebtoken.security.SignatureException e) {
            log.warn("JWT chữ ký không hợp lệ: {}", e.getMessage());
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                    9002, "Token không hợp lệ. Chữ ký bị giả mạo.");
            return;
        } catch (io.jsonwebtoken.MalformedJwtException e) {
            log.warn("JWT định dạng sai: {}", e.getMessage());
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                    9003, "Token không đúng định dạng.");
            return;
        } catch (Exception e) {
            log.error("Lỗi xác thực JWT:", e);
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                    9999, "Lỗi xác thực không xác định.");
            return;
        }
        filterChain.doFilter(request, response);
    }
    private void writeErrorResponse(HttpServletResponse response, int httpStatus,
                                    int errorCode, String message) throws IOException {
        response.setStatus(httpStatus);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ApiResponse<?> apiResponse = ApiResponse.error(errorCode, message);
        response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
    }
}
