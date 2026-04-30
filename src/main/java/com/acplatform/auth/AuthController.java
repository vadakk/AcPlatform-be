package com.acplatform.auth;

import com.acplatform.auth.dto.AuthResponse;
import com.acplatform.auth.dto.LoginRequest;
import com.acplatform.auth.dto.LogoutRequest;
import com.acplatform.auth.dto.RefreshRequest;
import com.acplatform.auth.dto.RegisterRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Self-registration, login, JWT refresh and logout")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @Operation(summary = "Register a new user and receive an initial token pair")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request,
                                                 HttpServletRequest http) {
        AuthResponse response = auth.register(request, userAgent(http), ipAddress(http));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Authenticate with email + password")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request,
                              HttpServletRequest http) {
        return auth.login(request, userAgent(http), ipAddress(http));
    }

    @Operation(summary = "Rotate a refresh token, returning a new token pair")
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request,
                                HttpServletRequest http) {
        return auth.refresh(request.refreshToken(), userAgent(http), ipAddress(http));
    }

    @Operation(summary = "Revoke the supplied refresh token (best-effort logout)")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        auth.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    private static String userAgent(HttpServletRequest request) {
        return request.getHeader("User-Agent");
    }

    /**
     * Best-effort client IP. Trusts X-Forwarded-For when present (typical
     * behind a reverse proxy); falls back to the direct remote address.
     * In production, only honor X-Forwarded-For if the proxy is trusted.
     */
    private static String ipAddress(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
