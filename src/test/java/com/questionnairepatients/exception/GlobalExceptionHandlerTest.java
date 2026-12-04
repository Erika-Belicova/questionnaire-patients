package com.questionnairepatients.exception;

import com.questionnairepatients.dto.common.ApiErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);

        // chemin de requête fixe pour les réponses d'erreur
        when(request.getRequestURI()).thenReturn("/participations");
    }

    @Test
    void shouldReturnBadRequestWhenValidationFails() throws NoSuchMethodException {
        // arrange : échec de validation sur le champ firstName d'un patient
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "patient");

        bindingResult.addError(
                new FieldError("patient", "firstName", "Le prénom est obligatoire")
        );

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(
                        new MethodParameter(
                                getClass().getDeclaredMethod("testMethod", String.class),
                                0
                        ),
                        bindingResult
                );

        // act
        ResponseEntity<@NonNull ApiErrorResponseDTO> response =
                handler.handleValidationException(exception, request);

        // assert : statut HTTP et erreur propre au champ
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).isEqualTo("La requête contient des données invalides");
        assertThat(response.getBody().getValidationErrors())
                .containsEntry("firstName", "Le prénom est obligatoire");
    }

    @Test
    void shouldReturnBadRequestWhenAnswersAreInvalid() {
        // arrange : réponse invalide à la question Q1
        InvalidAnswersException exception =
                new InvalidAnswersException(
                        Map.of("Q1", "doit être un nombre entier entre 1 et 5")
                );

        // act
        ResponseEntity<@NonNull ApiErrorResponseDTO> response =
                handler.handleInvalidAnswers(exception, request);

        // assert : la réponse contient l'erreur propre à la question
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Une ou plusieurs réponses sont invalides");
        assertThat(response.getBody().getValidationErrors())
                .containsEntry("Q1", "doit être un nombre entier entre 1 et 5");
    }

    @Test
    void shouldReturnBadRequestWhenRequestBodyIsUnreadable() {
        // arrange : corps de requête mal formé
        HttpInputMessage inputMessage = mock(HttpInputMessage.class);

        HttpMessageNotReadableException exception =
                new HttpMessageNotReadableException("JSON mal formé", inputMessage);

        // act
        ResponseEntity<@NonNull ApiErrorResponseDTO> response =
                handler.handleUnreadableBody(exception, request);

        // assert : la requête est refusée
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Le corps de la requête est absent ou mal formé");
    }

    @Test
    void shouldReturnBadRequestWhenParameterTypeIsInvalid() throws NoSuchMethodException {
        // arrange : paramètre page invalide
        MethodArgumentTypeMismatchException exception =
                new MethodArgumentTypeMismatchException(
                        "invalide",
                        Integer.class,
                        "page",
                        new MethodParameter(getClass().getDeclaredMethod("testMethod", String.class), 0),
                        new IllegalArgumentException("Numéro de page invalide")
                );

        // act
        ResponseEntity<@NonNull ApiErrorResponseDTO> response =
                handler.handleTypeMismatch(exception, request);

        // assert : le paramètre invalide est signalé
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Valeur invalide pour le paramètre 'page'");
    }

    @Test
    void shouldReturnNotFoundForMissingResource() {
        // arrange : ressource introuvable
        ResourceNotFoundException exception =
                new ResourceNotFoundException("Patient introuvable");

        // act
        ResponseEntity<@NonNull ApiErrorResponseDTO> response =
                handler.handleResourceNotFound(exception, request);

        // assert : le message de l'exception est renvoyé tel quel
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Patient introuvable");
    }

    @Test
    void shouldReturnConflictForResourceConflict() {
        // arrange : opération incompatible avec l'état de la ressource
        ResourceConflictException exception =
                new ResourceConflictException("Le patient a encore des participations");

        // act
        ResponseEntity<@NonNull ApiErrorResponseDTO> response =
                handler.handleResourceConflict(exception, request);

        // assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Le patient a encore des participations");
    }

    @Test
    void shouldReturnInternalServerErrorForUnexpectedException() {
        // arrange : erreur inattendue de l'application
        RuntimeException exception = new RuntimeException("Erreur interne de la base de données");

        // act
        ResponseEntity<@NonNull ApiErrorResponseDTO> response =
                handler.handleGeneralException(exception, request);

        // assert : aucun détail interne n'est exposé dans la réponse
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Une erreur inattendue s'est produite");
    }

    @Test
    void shouldPreserveSpringExceptionStatus() {
        // arrange : méthode HTTP non supportée
        HttpRequestMethodNotSupportedException exception =
                new HttpRequestMethodNotSupportedException("POST");

        // act
        ResponseEntity<@NonNull ApiErrorResponseDTO> response =
                handler.handleGeneralException(exception, request);

        // assert : le statut d'origine est conservé, avec le libellé HTTP standard
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Method Not Allowed");
    }

    // méthode minimale servant uniquement à obtenir le MethodParameter exigé par Spring
    private void testMethod(String value) {
    }

}