package kz.quickbites.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import kz.quickbites.common.ApiException;
import kz.quickbites.user.AppUser;
import kz.quickbites.user.UserRepository;
import kz.quickbites.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

class AuthServiceTest {
    private static final String PASSWORD = "a-long-password-123";

    private UserRepository users;
    private JwtEncoder jwtEncoder;
    private PasswordEncoder passwordEncoder;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        jwtEncoder = mock(JwtEncoder.class);
        passwordEncoder = new BCryptPasswordEncoder(4); // low cost = fast tests
        auth = new AuthService(users, passwordEncoder, jwtEncoder, 120, "kbtu.kz");
    }

    // ---------- helpers ----------

    private void stubJwt() {
        Jwt jwt = new Jwt("test-token", Instant.now(), Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"), Map.of("sub", "x"));
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);
    }

    private AppUser existingUser(String email, boolean active) {
        AppUser user = new AppUser("Test", email, passwordEncoder.encode(PASSWORD), UserRole.STUDENT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        user.setActive(active);
        return user;
    }

    private void stubSaveAssignsId() {
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });
    }

    // ---------- register ----------

    @Test
    void registerCreatesStudentWithUniversityEmail() {
        stubJwt();
        stubSaveAssignsId();
        when(users.existsByEmailIgnoreCase("aigerim@kbtu.kz")).thenReturn(false);

        AuthDtos.AuthResponse response = auth.register(
                new AuthDtos.RegisterRequest("Aigerim", "aigerim@kbtu.kz", PASSWORD));

        assertEquals("Bearer", response.tokenType());
        assertEquals("test-token", response.accessToken());
        assertEquals(UserRole.STUDENT, response.user().role());
        assertEquals("aigerim@kbtu.kz", response.user().email());
    }

    @Test
    void registerNormalizesEmailToLowerCase() {
        stubJwt();
        stubSaveAssignsId();
        when(users.existsByEmailIgnoreCase("aigerim@kbtu.kz")).thenReturn(false);

        AuthDtos.AuthResponse response = auth.register(
                new AuthDtos.RegisterRequest("Aigerim", "  Aigerim@KBTU.KZ ", PASSWORD));

        assertEquals("aigerim@kbtu.kz", response.user().email());
    }

    @Test
    void registerNeverStoresPlainTextPassword() {
        stubJwt();
        stubSaveAssignsId();
        when(users.existsByEmailIgnoreCase("aigerim@kbtu.kz")).thenReturn(false);

        auth.register(new AuthDtos.RegisterRequest("Aigerim", "aigerim@kbtu.kz", PASSWORD));

        org.mockito.ArgumentCaptor<AppUser> captor = org.mockito.ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(captor.capture());
        assertNotEquals(PASSWORD, captor.getValue().getPasswordHash());
        assertNotNull(captor.getValue().getPasswordHash());
        assertEquals(true, passwordEncoder.matches(PASSWORD, captor.getValue().getPasswordHash()));
    }

    @Test
    void registerRejectsNonUniversityEmail() {
        ApiException ex = assertThrows(ApiException.class, () -> auth.register(
                new AuthDtos.RegisterRequest("Hacker", "someone@gmail.com", PASSWORD)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(users, never()).save(any());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmailIgnoreCase("aigerim@kbtu.kz")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> auth.register(
                new AuthDtos.RegisterRequest("Aigerim", "aigerim@kbtu.kz", PASSWORD)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(users, never()).save(any());
    }

    // ---------- login ----------

    @Test
    void loginWithCorrectPasswordReturnsToken() {
        stubJwt();
        AppUser user = existingUser("aigerim@kbtu.kz", true);
        when(users.findByEmailIgnoreCase("aigerim@kbtu.kz")).thenReturn(Optional.of(user));

        AuthDtos.AuthResponse response = auth.login(
                new AuthDtos.LoginRequest("aigerim@kbtu.kz", PASSWORD));

        assertEquals("test-token", response.accessToken());
        assertEquals(UserRole.STUDENT, response.user().role());
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() {
        AppUser user = existingUser("aigerim@kbtu.kz", true);
        when(users.findByEmailIgnoreCase("aigerim@kbtu.kz")).thenReturn(Optional.of(user));

        ApiException ex = assertThrows(ApiException.class, () -> auth.login(
                new AuthDtos.LoginRequest("aigerim@kbtu.kz", "wrong-password-999")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void loginWithUnknownEmailIsUnauthorized() {
        when(users.findByEmailIgnoreCase("nobody@kbtu.kz")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> auth.login(
                new AuthDtos.LoginRequest("nobody@kbtu.kz", PASSWORD)));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void deactivatedUserCannotLogIn() {
        AppUser user = existingUser("aigerim@kbtu.kz", false);
        when(users.findByEmailIgnoreCase("aigerim@kbtu.kz")).thenReturn(Optional.of(user));

        ApiException ex = assertThrows(ApiException.class, () -> auth.login(
                new AuthDtos.LoginRequest("aigerim@kbtu.kz", PASSWORD)));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }
}
