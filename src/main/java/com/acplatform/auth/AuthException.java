package com.acplatform.auth;

/**
 * Base type for predictable authentication-flow errors that should
 * surface as 4xx, not 500. Mapped by GlobalExceptionHandler.
 */
public class AuthException extends RuntimeException {

    public AuthException(String message) {
        super(message);
    }

    public AuthException(String message, Throwable cause) {
        super(message, cause);
    }

    /** 409: registration with an email that is already in use. */
    public static class EmailAlreadyRegistered extends AuthException {
        public EmailAlreadyRegistered(String email) {
            super("Email already registered: " + email);
        }
    }

    /** 401: bad email/password, or refresh token unknown/expired/revoked. */
    public static class InvalidCredentials extends AuthException {
        public InvalidCredentials(String message) {
            super(message);
        }
    }

    /** 403: user is suspended or marked deleted. */
    public static class AccountNotActive extends AuthException {
        public AccountNotActive(String message) {
            super(message);
        }
    }
}
