package com.digicheese.digi_v2.exceptions;

import com.digicheese.digi_v2.dtos.ErrorResponseDTO;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String AUTHENTICATION_REQUIRED = "Authentification requise";
    private static final String INVALID_CREDENTIALS = "Identifiants invalides";
    private static final String SESSION_EXPIRED = "Session expirée";
    private static final String ACCESS_DENIED = "Accès refusé";
    private static final String RESOURCE_NOT_FOUND = "Ressource introuvable";
    private static final String INVALID_REQUEST = "Requête invalide";
    private static final String DATA_CONFLICT =
            "Opération impossible : elle est en conflit avec des données existantes";
    private static final String UNSUPPORTED_CONTENT_TYPE = "Type de contenu non supporté, utilisez application/json";
    private static final String INTERNAL_ERROR = "Une erreur interne est survenue";

    @ExceptionHandler(ExpiredJwtException.class)
    public ResponseEntity<ErrorResponseDTO> handleExpiredJwt(
            ExpiredJwtException exception, HttpServletRequest request) {
        logger.warn("Token expiré sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.UNAUTHORIZED, SESSION_EXPIRED, request);
    }

    @ExceptionHandler(JwtException.class)
    public ResponseEntity<ErrorResponseDTO> handleJwt(JwtException exception, HttpServletRequest request) {
        logger.warn("Token invalide sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.UNAUTHORIZED, AUTHENTICATION_REQUIRED, request);
    }

    @ExceptionHandler({BadCredentialsException.class, DisabledException.class, UsernameNotFoundException.class})
    public ResponseEntity<ErrorResponseDTO> handleBadCredentials(
            AuthenticationException exception, HttpServletRequest request) {
        logger.warn("Échec d'authentification sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseDTO> handleAuthentication(
            AuthenticationException exception, HttpServletRequest request) {
        logger.warn("Authentification refusée sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.UNAUTHORIZED, AUTHENTICATION_REQUIRED, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(
            AccessDeniedException exception, HttpServletRequest request) {
        logger.warn("Accès refusé sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.FORBIDDEN, ACCESS_DENIED, request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> fieldErrors = new HashMap<>();
        exception
                .getBindingResult()
                .getFieldErrors()
                .forEach(fieldError -> fieldErrors.put(
                        fieldError.getField(),
                        fieldError.isBindingFailure() ? "Valeur invalide" : fieldError.getDefaultMessage()));

        logger.warn("Validation échouée sur {} : {}", request.getRequestURI(), fieldErrors);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponseDTO(
                        Instant.now(),
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        INVALID_REQUEST,
                        request.getRequestURI(),
                        fieldErrors));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleResourceNotFound(
            ResourceNotFoundException exception, HttpServletRequest request) {
        logger.warn("Ressource introuvable sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler({DuplicateResourceException.class, SystemRoleException.class})
    public ResponseEntity<ErrorResponseDTO> handleConflict(RuntimeException exception, HttpServletRequest request) {
        logger.warn("Conflit de ressource sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(BusinessConflictException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusinessConflict(
            BusinessConflictException exception, HttpServletRequest request) {
        logger.warn("Conflit métier sur {} : {}", request.getRequestURI(), exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponseDTO(
                        Instant.now(),
                        HttpStatus.CONFLICT.value(),
                        HttpStatus.CONFLICT.getReasonPhrase(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        exception.getFieldErrors()));
    }

    @ExceptionHandler(EmailException.class)
    public ResponseEntity<ErrorResponseDTO> handleEmail(EmailException exception, HttpServletRequest request) {
        logger.warn("Email non envoyé sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), request);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusinessRule(
            BusinessRuleException exception, HttpServletRequest request) {
        logger.warn("Règle métier non respectée sur {} : {}", request.getRequestURI(), exception.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(new ErrorResponseDTO(
                        Instant.now(),
                        HttpStatus.UNPROCESSABLE_CONTENT.value(),
                        HttpStatus.UNPROCESSABLE_CONTENT.getReasonPhrase(),
                        exception.getMessage(),
                        request.getRequestURI(),
                        exception.getFieldErrors()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataIntegrityViolation(
            DataIntegrityViolationException exception, HttpServletRequest request) {
        logger.warn(
                "Contrainte de base de données violée sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.CONFLICT, DATA_CONFLICT, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        logger.warn("Méthode {} non supportée sur {}", exception.getMethod(), request.getRequestURI());
        return build(
                HttpStatus.METHOD_NOT_ALLOWED,
                exception.getHeaders(),
                "Méthode " + exception.getMethod() + " non supportée pour cette adresse",
                request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
        logger.warn("Type de contenu {} non supporté sur {}", exception.getContentType(), request.getRequestURI());
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, exception.getHeaders(), UNSUPPORTED_CONTENT_TYPE, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnreadableBody(
            HttpMessageNotReadableException exception, HttpServletRequest request) {
        logger.warn("Corps de requête illisible sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST, request);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponseDTO> handleInvalidParameter(Exception exception, HttpServletRequest request) {
        logger.warn("Paramètre de requête invalide sur {} : {}", request.getRequestURI(), exception.getMessage());
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST, request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(HttpServletRequest request) {
        logger.warn("Ressource introuvable : {}", request.getRequestURI());
        return build(HttpStatus.NOT_FOUND, RESOURCE_NOT_FOUND, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleUnexpected(Exception exception, HttpServletRequest request) {
        logger.error("Erreur inattendue sur {}", request.getRequestURI(), exception);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR, request);
    }

    private ResponseEntity<ErrorResponseDTO> build(HttpStatus status, String message, HttpServletRequest request) {
        return build(status, HttpHeaders.EMPTY, message, request);
    }

    private ResponseEntity<ErrorResponseDTO> build(
            HttpStatus status, HttpHeaders headers, String message, HttpServletRequest request) {
        return ResponseEntity.status(status)
                .headers(headers)
                .body(new ErrorResponseDTO(
                        Instant.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI()));
    }
}
