package com.oji.mini_crm_server.controller;

import com.oji.mini_crm_server.controller.UserController.AuthResponse;
import com.oji.mini_crm_server.controller.UserController.RefreshRequest;
import com.oji.mini_crm_server.dto.LoginRequest;
import com.oji.mini_crm_server.dto.RegisterRequest;
import com.oji.mini_crm_server.model.Role;
import com.oji.mini_crm_server.model.User;
import com.oji.mini_crm_server.service.JwtService;
import com.oji.mini_crm_server.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private UserController controller;

    @Test
    void register_shouldReturnUser() {
        RegisterRequest req = new RegisterRequest("u1", "Full", "u1@example.com", "pass", Role.USER);
        User saved = new User();
        saved.setUserName("u1");

        when(userService.register(any(RegisterRequest.class))).thenReturn(saved);

        User result = controller.register(req);
        assertThat(result.getUserName()).isEqualTo("u1");
    }

    @Test
    void login_success_shouldReturnTokens() {
        LoginRequest req = new LoginRequest("u1", "pass");

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getName()).thenReturn("u1");

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateAccessToken("u1")).thenReturn("access-123");
        when(jwtService.generateRefreshToken("u1")).thenReturn("refresh-456");

        ResponseEntity<?> response = controller.login(req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isInstanceOf(AuthResponse.class);

        AuthResponse authResponse = (AuthResponse) response.getBody();
        assertThat(authResponse.accessToken()).isEqualTo("access-123");
        assertThat(authResponse.refreshToken()).isEqualTo("refresh-456");
    }

    @Test
    void login_failure_shouldReturnUnauthorized() {
        LoginRequest req = new LoginRequest("u1", "bad");

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(false);

        when(authenticationManager.authenticate(any())).thenReturn(auth);

        ResponseEntity<?> response = controller.login(req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isEqualTo("Login failed");
    }

    @Test
    void refreshToken_valid_shouldReturnNewAccessToken() {
        RefreshRequest req = new RefreshRequest("valid-refresh-token");

        when(jwtService.isRefreshTokenValid("valid-refresh-token")).thenReturn(true);
        when(jwtService.extractUserName("valid-refresh-token")).thenReturn("u1");
        when(jwtService.generateAccessToken("u1")).thenReturn("new-access-token");

        ResponseEntity<?> response = controller.refreshToken(req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        AuthResponse authResponse = (AuthResponse) response.getBody();
        assertThat(authResponse.accessToken()).isEqualTo("new-access-token");
        assertThat(authResponse.refreshToken()).isEqualTo("valid-refresh-token");
    }

    @Test
    void refreshToken_invalid_shouldReturnUnauthorized() {
        RefreshRequest req = new RefreshRequest("expired-or-invalid-token");

        when(jwtService.isRefreshTokenValid("expired-or-invalid-token")).thenReturn(false);

        ResponseEntity<?> response = controller.refreshToken(req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isEqualTo("Refresh token expired or invalid");
    }
}