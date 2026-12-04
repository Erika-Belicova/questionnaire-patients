package com.questionnairepatients.dto.participation;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * DTO représentant une réponse renvoyée par l'API.
 * Contient le code de la question et la valeur de la réponse.
 */
@Data
@Schema(description = "Informations sur une réponse")
public class AnswerResponseDTO {

    @Schema(description = "Code de la question concernée", example = "Q1")
    private String questionCode;

    @Schema(description = "Valeur de la réponse", example = "4")
    private Object value;

}