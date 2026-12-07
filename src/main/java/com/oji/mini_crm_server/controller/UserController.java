package com.oji.mini_crm_server.controller;

import com.oji.mini_crm_server.dto.LoginRequest;
import com.oji.mini_crm_server.dto.RegisterRequest;
import com.oji.mini_crm_server.model.User;
import com.oji.mini_crm_server.service.JwtService;
import com.oji.mini_crm_server.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class UserController {
    private final UserService userService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public UserController(UserService userService, JwtService jwtService, AuthenticationManager authenticationManager) {
        this.userService = userService;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @PostMapping("/api/user/register")
    public User register(@RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    @GetMapping("/api/user/{userName}")
    public User getUserByName(@PathVariable("userName") String userName) {
        return userService.getUser(userName);
    }

    // 2. Update Login endpoint to return both tokens
    @PostMapping("/api/user/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUserName(), loginRequest.getPassword())
        );

        if (authentication.isAuthenticated()) {
            String accessToken = jwtService.generateAccessToken(authentication.getName());
            String refreshToken = jwtService.generateRefreshToken(authentication.getName());
            return ResponseEntity.ok(new AuthResponse(accessToken, refreshToken));
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Login failed");
        }
    }

    // 3. Add Refresh endpoint
    @PostMapping("/api/user/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody RefreshRequest request) {
        String refreshToken = request != null ? request.refreshToken() : null;

        if (jwtService.isRefreshTokenValid(refreshToken)) {
            String username = jwtService.extractUserName(refreshToken);
            String newAccessToken = jwtService.generateAccessToken(username);
            // Issue a new access token (and optionally rotate the refresh token)
            return ResponseEntity.ok(new AuthResponse(newAccessToken, refreshToken));
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Refresh token expired or invalid");
    }

    // 1. Create a simple DTO (or record) for the response
    public record AuthResponse(String accessToken, String refreshToken) {
    }

    public record RefreshRequest(String refreshToken) {
    }
}