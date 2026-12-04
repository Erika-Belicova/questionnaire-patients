package com.questionnairepatients.dto.questionnaire;

import com.questionnairepatients.model.enums.QuestionType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * DTO représentant une question renvoyée par l'API.
 * Expose les informations de la question et les règles de validation de sa réponse.
 */
@Data
@Schema(description = "Informations sur une question")
public class QuestionResponseDTO {

    @Schema(description = "Identifiant stable de la question", example = "Q1")
    private String code;

    @Schema(description = "Intitulé de la question", example = "Comment évaluez-vous la qualité de l’accueil dans le service ?")
    private String label;

    @Schema(description = "Type de réponse attendu", example = "INTEGER")
    private QuestionType type;

    @Schema(description = "Indique si une réponse est obligatoire", example = "true")
    private boolean required;

    @Schema(description = "Valeur minimale autorisée pour une question de type INTEGER", example = "1")
    private Integer min;

    @Schema(description = "Valeur maximale autorisée pour une question de type INTEGER", example = "5")
    private Integer max;

    @Schema(description = "Choix autorisés pour une question de type SINGLE_CHOICE", example = "[\"Oui\", \"Non\", \"Partiellement\"]")
    private List<String> options;

    @Schema(description = "Longueur maximale pour une question de type TEXT", example = "500")
    private Integer maxLength;

}