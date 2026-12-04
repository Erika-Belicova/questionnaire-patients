package com.questionnairepatients.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

/**
 * DTO représentant une réponse d'erreur standardisée de l'API.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Réponse d'erreur de l'API")
public class ApiErrorResponseDTO {

    @Schema(description = "Code de statut HTTP", example = "400")
    private int status;

    @Schema(description = "Libellé du statut HTTP", example = "Bad Request")
    private String error;

    @Schema(description = "Message d'erreur détaillé",
            example = "Une ou plusieurs réponses sont invalides")
    private String message;

    @Schema(description = "Chemin de la requête", example = "/participations")
    private String path;

    @Schema(description = "Erreurs de validation indexées par nom de champ ou code de question",
            example = "{\"Q1\": \"doit être un nombre entier entre 1 et 5\"}")
    private Map<String, String> validationErrors;

    @Schema(description = "Date et heure de l'erreur")
    private Instant timestamp;

}