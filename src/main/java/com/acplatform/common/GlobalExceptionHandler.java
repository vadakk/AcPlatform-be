package com.acplatform.common;

import com.acplatform.auth.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

/**
 * Centralized REST error mapping. Produces RFC 7807 ProblemDetail bodies.
 *
 * <p>Generic exceptions are returned as 500 without exposing internals.
 * Predictable domain errors (auth, validation, not-found, ...) are mapped
 * to specific 4xx codes.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final URI TYPE_VALIDATION = URI.create("urn:problem-type:validation-error");
    private static final URI TYPE_AUTH       = URI.create("urn:problem-type:authentication-error");
    private static final URI TYPE_FORBIDDEN  = URI.create("urn:problem-type:access-denied");
    private static final URI TYPE_CONFLICT   = URI.create("urn:problem-type:conflict");
    private static final URI TYPE_INTERNAL   = URI.create("urn:problem-type:internal-error");

    // ---- Validation -------------------------------------------------

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail onValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> new FieldError(fe.getField(), fe.getDefaultMessage()))
            .toList();

        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "One or more fields are invalid"
        );
        pd.setType(TYPE_VALIDATION);
        pd.setTitle("Validation failed");
        pd.setInstance(URI.create(request.getRequestURI()));
        pd.setProperty("errors", errors);
        return pd;
    }

    // ---- Auth flow --------------------------------------------------

    @ExceptionHandler(AuthException.EmailAlreadyRegistered.class)
    public ProblemDetail onEmailAlreadyRegistered(AuthException.EmailAlreadyRegistered ex,
                                                  HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, TYPE_CONFLICT, "Email already registered",
            ex.getMessage(), request);
    }

    @ExceptionHandler({
        AuthException.InvalidCredentials.class,
        BadCredentialsException.class
    })
    public ProblemDetail onInvalidCredentials(Exception ex, HttpServletRequest request) {
        return problem(HttpStatus.UNAUTHORIZED, TYPE_AUTH, "Authentication failed",
            ex.getMessage(), request);
    }

    @ExceptionHandler({
        AuthException.AccountNotActive.class,
        DisabledException.class
    })
    public ProblemDetail onAccountNotActive(Exception ex, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, TYPE_FORBIDDEN, "Account not active",
            ex.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail onAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, TYPE_FORBIDDEN, "Access denied",
            "You do not have permission to perform this action", request);
    }

    // ---- ResponseStatusException (service-layer 4xx) ----------------

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail onResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;
        String reason = ex.getReason() != null ? ex.getReason() : status.getReasonPhrase();
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, reason);
        pd.setInstance(URI.create(request.getRequestURI()));
        return pd;
    }

    // ---- Fallback ---------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ProblemDetail onUnexpected(Exception ex, HttpServletRequest request) {
        // Log with full stack here when a logger is wired in.
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, TYPE_INTERNAL,
            "Unexpected error", "An unexpected error occurred", request);
    }

    // ---- Helpers ----------------------------------------------------

    private static ProblemDetail problem(HttpStatus status, URI type, String title,
                                         String detail, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(type);
        pd.setTitle(title);
        pd.setInstance(URI.create(request.getRequestURI()));
        return pd;
    }

    public record FieldError(String field, String message) {
    }
}
