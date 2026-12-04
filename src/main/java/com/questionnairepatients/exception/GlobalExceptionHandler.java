package com.questionnairepatients.exception;

import com.questionnairepatients.dto.common.ApiErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Gestion centralisée des erreurs de l'API.
 * Convertit les exceptions en réponses HTTP au format commun ApiErrorResponseDTO.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // erreurs de validation de la requête, avec le message de chaque champ invalide
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<@NonNull ApiErrorResponseDTO> handleValidationException(
            @NonNull MethodArgumentNotValidException exception,
            @NonNull HttpServletRequest request) {

        Map<String, String> validationErrors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        error -> error.getDefaultMessage() != null
                                ? error.getDefaultMessage()
                                : "Valeur invalide",
                        (existing, replacement) -> existing
                ));

        logger.debug("Validation de la requête échouée : {}", validationErrors);

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "La requête contient des données invalides",
                request,
                validationErrors
        );
    }

    // réponses qui ne respectent pas les règles du questionnaire
    @ExceptionHandler(InvalidAnswersException.class)
    public ResponseEntity<@NonNull ApiErrorResponseDTO> handleInvalidAnswers(
            @NonNull InvalidAnswersException exception,
            @NonNull HttpServletRequest request) {

        logger.debug("Réponses invalides : {}", exception.getErrors());

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Une ou plusieurs réponses sont invalides",
                request,
                exception.getErrors()
        );
    }

    // corps de requête absent ou JSON invalide
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<@NonNull ApiErrorResponseDTO> handleUnreadableBody(
            @NonNull HttpMessageNotReadableException exception,
            @NonNull HttpServletRequest request) {

        logger.debug("Corps de requête illisible : {}", exception.getMessage());

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Le corps de la requête est absent ou mal formé",
                request
        );
    }

    // paramètre du mauvais type, par exemple un numéro de page qui n'est pas un nombre
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<@NonNull ApiErrorResponseDTO> handleTypeMismatch(
            @NonNull MethodArgumentTypeMismatchException exception,
            @NonNull HttpServletRequest request) {

        logger.debug("Paramètre invalide {} : {}", exception.getName(), exception.getValue());

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Valeur invalide pour le paramètre '" + exception.getName() + "'",
                request
        );
    }

    // ressource demandée introuvable
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<@NonNull ApiErrorResponseDTO> handleResourceNotFound(
            @NonNull ResourceNotFoundException exception,
            @NonNull HttpServletRequest request) {

        logger.debug("Ressource introuvable : {}", exception.getMessage());

        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                request
        );
    }

    // opération impossible en raison de l'état actuel de la ressource
    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<@NonNull ApiErrorResponseDTO> handleResourceConflict(
            @NonNull ResourceConflictException exception,
            @NonNull HttpServletRequest request) {

        logger.debug("Conflit sur la ressource : {}", exception.getMessage());

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                request
        );
    }

    // erreurs inattendues, sans exposer de détails internes
    @ExceptionHandler(Exception.class)
    public ResponseEntity<@NonNull ApiErrorResponseDTO> handleGeneralException(
            @NonNull Exception exception,
            @NonNull HttpServletRequest request) {

        // conserve le statut des exceptions propres à Spring MVC, comme une méthode non supportée (405)
        // ou une route inconnue (404), au lieu de les transformer en erreur 500
        if (exception instanceof ErrorResponse errorResponse) {
            HttpStatus status = HttpStatus.valueOf(errorResponse.getStatusCode().value());

            logger.debug("Requête rejetée : {}", exception.getMessage());

            return buildErrorResponse(status, status.getReasonPhrase(), request);
        }

        logger.error("Erreur inattendue de l'application", exception);

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Une erreur inattendue s'est produite",
                request
        );
    }

    // construit une réponse d'erreur standardisée, sans erreurs de validation
    private ResponseEntity<@NonNull ApiErrorResponseDTO> buildErrorResponse(
            @NonNull HttpStatus status,
            @NonNull String message,
            @NonNull HttpServletRequest request) {

        return buildErrorResponse(status, message, request, null);
    }

    // construit une réponse d'erreur standardisée, avec les éventuelles erreurs de validation par champ
    private ResponseEntity<@NonNull ApiErrorResponseDTO> buildErrorResponse(
            @NonNull HttpStatus status,
            @NonNull String message,
            @NonNull HttpServletRequest request,
            Map<String, String> validationErrors) {

        ApiErrorResponseDTO response = new ApiErrorResponseDTO();

        response.setStatus(status.value());
        response.setError(status.getReasonPhrase());
        response.setMessage(message);
        response.setPath(request.getRequestURI());
        response.setTimestamp(Instant.now());
        response.setValidationErrors(validationErrors);

        return ResponseEntity.status(status).body(response);
    }

}