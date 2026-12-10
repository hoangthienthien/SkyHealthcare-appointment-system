package net.codejava.medical.security;


import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import net.codejava.medical.common.ApiResponse;
import net.codejava.medical.security.custom.CustomUserDetailsService;
import net.codejava.medical.security.jwt.JwtAuthenticationFilter;
import org.springframework.boot.security.autoconfigure.SecurityProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity   // Bật @PreAuthorize, @PostAuthorize, @Secured trên method
@RequiredArgsConstructor
public class SecurityConfig {
    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    //1. Mã hóa mật khẩu bằng BCrypt
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    //2. Provider xác thực: Dùng UserDetailsService + BCrypt
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }
    //3. AuthenticationManager: Dùng cho AuthController khi login
    @Bean
    public AuthenticationManager authenticationManager(HttpSecurity http) throws Exception {
        return http.getSharedObject(AuthenticationManagerBuilder.class)
                .authenticationProvider(authenticationProvider())
                .build();
    }

    //4. chuỗi bảo mật chính
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                //Tắt CSRF (Vì dùng JWT stateless, không dùng cookie session)
                .csrf(AbstractHttpConfigurer::disable)
                //Bật CORS mặc định
                .cors(Customizer.withDefaults())

                //CẤU HÌNH PHÂN QUYỀN THEO URL
                .authorizeHttpRequests(auth -> auth
                        // PUBLIC: Ai cũng truy cập được
                        .requestMatchers("/api/v1/auth/login").permitAll()
                        .requestMatchers("/api/v1/auth/refresh-token").permitAll()
                        .requestMatchers("/api/v1/auth/register").permitAll()
                        // TẤT CẢ CÒN LẠI: Phải đăng nhập
                        // (Phân quyền chi tiết sẽ dùng @PreAuthorize trên từng method)
                        .anyRequest().authenticated()
                )
                // ===== XỬ LÝ LỖI SECURITY =====
                .exceptionHandling(exception -> exception
                        // 401: Chưa đăng nhập (không có token hoặc token hết hạn)
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            ApiResponse<?> body = ApiResponse.error(9010,
                                    "Bạn chưa đăng nhập. Vui lòng gửi token hợp lệ.");
                            response.getWriter().write(objectMapper.writeValueAsString(body));
                        })
                        // 403: Đã đăng nhập nhưng KHÔNG ĐỦ QUYỀN
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            ApiResponse<?> body = ApiResponse.error(9020,
                                    "Bạn không có quyền truy cập tài nguyên này.");
                            response.getWriter().write(objectMapper.writeValueAsString(body));
                        })
                )
                // Chèn JwtFilter VÀO TRƯỚC UsernamePasswordAuthenticationFilter
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

}
