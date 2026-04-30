package com.acplatform.auth;

import com.acplatform.auth.dto.AuthResponse;
import com.acplatform.auth.dto.LoginRequest;
import com.acplatform.auth.dto.RegisterRequest;
import com.acplatform.user.AppUser;
import com.acplatform.user.AppUserRepository;
import com.acplatform.user.RefreshToken;
import com.acplatform.user.UserStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestrates the authentication flows: registration, login, refresh-token
 * rotation, and logout. All public methods are transactional.
 */
@Service
public class AuthService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwt;
    private final RefreshTokenService refreshTokens;

    public AuthService(AppUserRepository users,
                       PasswordEncoder passwordEncoder,
                       JwtTokenService jwt,
                       RefreshTokenService refreshTokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, String userAgent, String ipAddress) {
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw new AuthException.EmailAlreadyRegistered(request.email());
        }

        AppUser user = AppUser.builder()
            .email(request.email().toLowerCase())
            .passwordHash(passwordEncoder.encode(request.password()))
            .firstName(request.firstName())
            .lastName(request.lastName())
            .phone(request.phone())
            .status(UserStatus.ACTIVE)
            .isSuperAdmin(false)
            .build();

        users.save(user);
        return issueTokens(user, userAgent, ipAddress);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String userAgent, String ipAddress) {
        AppUser user = users.findByEmailIgnoreCase(request.email())
            .orElseThrow(() -> new AuthException.InvalidCredentials("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new AuthException.InvalidCredentials("Invalid email or password");
        }

        switch (user.getStatus()) {
            case SUSPENDED -> throw new AuthException.AccountNotActive("Account is suspended");
            case DELETED   -> throw new AuthException.AccountNotActive("Account no longer exists");
            case ACTIVE    -> { /* proceed */ }
        }

        return issueTokens(user, userAgent, ipAddress);
    }

    /**
     * Validates the presented refresh token, rotates it (revokes the old,
     * issues a new one) and returns a fresh access+refresh pair.
     */
    @Transactional
    public AuthResponse refresh(String refreshTokenPlaintext, String userAgent, String ipAddress) {
        RefreshToken consumed = refreshTokens.consumeForRotation(refreshTokenPlaintext)
            .orElseThrow(() -> new AuthException.InvalidCredentials("Refresh token invalid or expired"));

        AppUser user = consumed.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AuthException.AccountNotActive("Account is not active");
        }

        return issueTokens(user, userAgent, ipAddress);
    }

    /**
     * Best-effort logout: revokes the presented refresh token if known.
     * The corresponding access token remains valid until natural expiry.
     */
    @Transactional
    public void logout(String refreshTokenPlaintext) {
        refreshTokens.revokeIfPresent(refreshTokenPlaintext);
    }

    private AuthResponse issueTokens(AppUser user, String userAgent, String ipAddress) {
        var access = jwt.issueAccessToken(user.getId(), user.getEmail());
        var refresh = refreshTokens.issue(user, userAgent, ipAddress);

        return new AuthResponse(
            user.getId(),
            user.getEmail(),
            access.value(),
            access.expiresAt(),
            refresh.plaintext(),
            refresh.expiresAt()
        );
    }
}
