package com.esport.match_tournament_service.exception;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({IllegalStateException.class,
            ObjectOptimisticLockingFailureException.class,
            DataIntegrityViolationException.class})
    public ResponseEntity<ProblemDetail> handleConflict(Exception ex) {
        String message = ex instanceof IllegalStateException
                ? ex.getMessage()
                : "Modification simultanée, réessaie";
        return build(HttpStatus.CONFLICT, message);
    }

    @ExceptionHandler(com.esport.match_tournament_service.identity.IdentityProviderException.class)
    public ResponseEntity<ProblemDetail> handleIdentityProvider(
            com.esport.match_tournament_service.identity.IdentityProviderException ex) {
        log.error("Identity provider error", ex);
        return build(HttpStatus.BAD_GATEWAY, "Le service des comptes (Keycloak) ne répond pas : rien n'a été modifié");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleBadRequest(IllegalArgumentException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> handleTooLarge(Exception ex) {
        return build(HttpStatus.BAD_REQUEST, "L'image est trop lourde (300 Ko maximum)");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            ConstraintViolationException.class})
    public ResponseEntity<ProblemDetail> handleMalformed(Exception ex) {
        return build(HttpStatus.BAD_REQUEST, "Requête mal formée");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " " + e.getDefaultMessage())
                .reduce((a, b) -> a + ", " + b)
                .orElse("Requête invalide");
        return build(HttpStatus.BAD_REQUEST, message);
    }

    /** Adresse inconnue, méthode non prévue, paramètre manquant, type de contenu… : le bon code 4xx au lieu d'une erreur 500. */
    @ExceptionHandler({org.springframework.web.servlet.resource.NoResourceFoundException.class,
            org.springframework.web.HttpRequestMethodNotSupportedException.class,
            org.springframework.web.HttpMediaTypeNotSupportedException.class,
            org.springframework.web.bind.ServletRequestBindingException.class})
    public ResponseEntity<ProblemDetail> handleWebError(Exception ex) {
        HttpStatus status = HttpStatus.valueOf(((org.springframework.web.ErrorResponse) ex).getStatusCode().value());
        return build(status, status == HttpStatus.NOT_FOUND ? "Adresse inconnue" : ex.getMessage());
    }

    /** ?sort=champInconnu : seul ce cas devient une erreur du client, les autres restent des erreurs internes journalisées. */
    @ExceptionHandler(org.springframework.dao.InvalidDataAccessApiUsageException.class)
    public ResponseEntity<ProblemDetail> handleDataAccess(org.springframework.dao.InvalidDataAccessApiUsageException ex) {
        if (ex.getMostSpecificCause() instanceof org.hibernate.query.sqm.PathElementException) {
            return build(HttpStatus.BAD_REQUEST, "Champ de tri inconnu");
        }
        return handleUnexpected(ex);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur inattendue");
    }

    /**
     * Problem Details (RFC 9457) : type, title, status, detail, instance.
     * « message » répète « detail » : c'est le champ que lisent les sites existants.
     */
    private ResponseEntity<ProblemDetail> build(HttpStatus status, String message) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("message", message);
        problem.setProperty("timestamp", LocalDateTime.now().toString());
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }
}
