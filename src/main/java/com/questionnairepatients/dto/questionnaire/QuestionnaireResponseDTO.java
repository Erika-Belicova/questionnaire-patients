package com.questionnairepatients.dto.questionnaire;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * DTO représentant un questionnaire renvoyé par l'API.
 * Expose les informations du questionnaire et ses questions.
 */
@Data
@Schema(description = "Informations sur un questionnaire")
public class QuestionnaireResponseDTO {

    @Schema(description = "Identifiant du questionnaire", example = "660000000000000000000001")
    private String id;

    @Schema(description = "Titre du questionnaire", example = "Sortie d'hospitalisation")
    private String title;

    @Schema(description = "Version du questionnaire", example = "1")
    private Integer version;

    @Schema(description = "Questions du questionnaire")
    private List<QuestionResponseDTO> questions;

}