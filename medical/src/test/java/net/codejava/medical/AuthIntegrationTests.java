package net.codejava.medical;

import net.codejava.medical.dto.auth.AuthResponse;
import net.codejava.medical.entity.auth.User;
import net.codejava.medical.repository.auth.RefreshTokenRepository;
import net.codejava.medical.repository.auth.RoleRepository;
import net.codejava.medical.repository.auth.UserRepository;
import net.codejava.medical.security.jwt.JwtService;
import net.codejava.medical.service.auth.RefreshTokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.jpa.open-in-view=false")
class AuthIntegrationTests {
    private static final String PASSWORD = "Auth-test-password-123";

    @Value("${local.server.port}")
    private int port;
    @Autowired private UserRepository users;
    @Autowired private RoleRepository roles;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private RefreshTokenService tokenService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ObjectMapper mapper;

    private final HttpClient client = HttpClient.newHttpClient();
    private User user;

    @BeforeEach
    void createAccount() {
        user = new User();
        user.setUsername("auth-test-" + UUID.randomUUID());
        user.setEmail(UUID.randomUUID() + "@test.local");
        user.setFullName("Auth integration test");
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setRoles(new HashSet<>(Set.of(roles.findByName("ROLE_ADMIN").orElseThrow())));
        user = users.saveAndFlush(user);
    }

    @AfterEach
    void deleteAccount() {
        if (user != null && user.getId() != null) {
            tokenService.deleteByUserId(user.getId());
            users.deleteById(user.getId());
        }
    }

    @Test
    void loginRefreshAndLogoutUseMigratedSchema() throws Exception {
        AuthResponse login = login();
        String rawToken = login.refreshToken();
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        var stored = tokens.findByTokenHash(hash).orElseThrow();
        assertNotEquals(rawToken, stored.getTokenHash());
        assertTrue(stored.getExpiryDate().isAfter(stored.getCreatedAt()));
        assertEquals(user.getUsername(), jwtService.extractUsername(login.accessToken()));
        assertTrue(jwtService.extractAuthorities(login.accessToken()).contains("ROLE_ADMIN"));
        assertTrue(jwtService.extractAuthorities(login.accessToken()).contains("user:read"));

        var refresh = post("/refresh-token", Map.of("refreshToken", rawToken), null);
        assertEquals(200, refresh.statusCode(), refresh.body());
        AuthResponse refreshed = mapper.readValue(refresh.body(), AuthEnvelope.class).result();
        assertEquals(rawToken, refreshed.refreshToken());
        assertEquals(user.getUsername(), jwtService.extractUsername(refreshed.accessToken()));

        // Logout must revoke tokens from every login for this account.
        String secondToken = login().refreshToken();
        var logout = post("/logout", Map.of(), refreshed.accessToken());
        assertEquals(200, logout.statusCode(), logout.body());
        assertTrue(tokens.findByTokenHash(hash).isEmpty());
        assertEquals(404, post("/refresh-token", Map.of("refreshToken", rawToken), null).statusCode());
        assertEquals(404, post("/refresh-token", Map.of("refreshToken", secondToken), null).statusCode());
    }

    @Test
    void expiredTokenIsRejectedAndRemoved() throws Exception {
        String rawToken = login().refreshToken();
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        Instant now = Instant.now();
        jdbc.update("UPDATE refresh_tokens SET created_at = ?, expires_at = ? WHERE token_hash = ?",
                Timestamp.from(now.minusSeconds(120)), Timestamp.from(now.minusSeconds(60)), hash);

        var response = post("/refresh-token", Map.of("refreshToken", rawToken), null);
        assertEquals(401, response.statusCode(), response.body());
        assertEquals(1008, mapper.readValue(response.body(), AuthEnvelope.class).code());
        assertTrue(tokens.findByTokenHash(hash).isEmpty());
    }

    @Test
    void missingAndUnknownTokensAreRejected() throws Exception {
        for (Map<String, String> body : java.util.List.of(
                Map.<String, String>of(), Map.of("refreshToken", ""),
                Map.of("refreshToken", UUID.randomUUID().toString()))) {
            var response = post("/refresh-token", body, null);
            assertEquals(404, response.statusCode(), response.body());
            assertEquals(1007, mapper.readValue(response.body(), AuthEnvelope.class).code());
        }
    }

    @Test
    void loginAcceptsNoAuthorizationHeaderAndIgnoresOtherSchemes() throws Exception {
        var request = HttpRequest.newBuilder(URI.create(baseUrl() + "/login"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("Authorization", "Basic ignored")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(
                        Map.of("username", user.getUsername(), "password", PASSWORD))))
                .build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        login();
    }

    private AuthResponse login() throws Exception {
        var response = post("/login", Map.of("username", user.getUsername(), "password", PASSWORD), null);
        assertEquals(200, response.statusCode(), response.body());
        return mapper.readValue(response.body(), AuthEnvelope.class).result();
    }

    @Test
    void emailCannotBeUsedInsteadOfUsername() throws Exception {
        assertTrue(users.existsByUsername(user.getUsername()));
        assertFalse(users.existsByUsername(user.getEmail()));
        assertTrue(users.findByUsername(user.getEmail()).isEmpty());
        var response = post("/login", Map.of("username", user.getEmail(), "password", PASSWORD), null);
        assertEquals(401, response.statusCode(), response.body());
        assertEquals(9011, mapper.readValue(response.body(), AuthEnvelope.class).code());
    }

    @Test
    void usernameIsRequiredInLoginRequest() throws Exception {
        for (Map<String, String> body : java.util.List.of(
                Map.of("password", PASSWORD),
                Map.of("username", "", "password", PASSWORD),
                Map.of("username", " \t\n", "password", PASSWORD),
                Map.of("username", "x".repeat(51), "password", PASSWORD),
                Map.of("email", user.getEmail(), "password", PASSWORD))) {
            var response = post("/login", body, null);
            assertEquals(400, response.statusCode(), response.body());
            assertEquals(1006, mapper.readValue(response.body(), ValidationEnvelope.class).code());
        }
    }

    @Test
    void databaseRequiresNonBlankUniqueUsername() {
        for (String invalidUsername : new String[] {null, "", " \t\n", user.getUsername()}) {
            assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                    "INSERT INTO users (username, email, full_name, password_hash) VALUES (?, ?, ?, ?)",
                    invalidUsername, UUID.randomUUID() + "@test.local", "Invalid account", user.getPassword()));
        }
    }

    @Test
    void migrationAssignsSeparateUsernamesToExistingSeedAccounts() {
        for (String username : java.util.List.of("admin", "patient", "doctor")) {
            var account = users.findByUsername(username).orElseThrow();
            assertEquals(username + "@test.local", account.getEmail());
            assertNotEquals(account.getEmail(), account.getUsername());
        }
    }

    private HttpResponse<String> post(String path, Map<String, String> body, String accessToken)
            throws Exception {
        var request = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String baseUrl() {
        return "http://localhost:" + port + "/api/v1/auth";
    }

    record AuthEnvelope(int code, String message, AuthResponse result) {}
    record ValidationEnvelope(int code, String message, Map<String, String> result) {}
}
