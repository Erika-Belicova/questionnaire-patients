package com.questionnairepatients.dto.participation;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * DTO représentant une réponse soumise par un patient.
 * Contient le code de la question et la valeur de la réponse.
 */
@Data
@Schema(description = "Réponse soumise à une question")
public class AnswerRequestDTO {

    @NotBlank(message = "Le code de la question est obligatoire")
    @Schema(description = "Code de la question concernée", example = "Q1")
    private String questionCode;

    @Schema(description = "Valeur de la réponse, selon le type de la question", example = "4")
    private Object value;

}