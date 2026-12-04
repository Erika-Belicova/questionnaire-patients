package com.questionnairepatients.dto.participation;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

/**
 * DTO utilisé pour créer la participation d'un patient.
 * Contient le patient, le questionnaire et les réponses soumises.
 */
@Data
@Schema(description = "Données nécessaires à la création d'une participation")
public class ParticipationRequestDTO {

    @NotBlank(message = "L'identifiant du patient est obligatoire")
    @Pattern(
            regexp = "^[a-fA-F0-9]{24}$",
            message = "L'identifiant du patient doit être un ObjectId MongoDB valide"
    )
    @Schema(description = "Identifiant du patient", example = "670000000000000000000005")
    private String patientId;

    @NotBlank(message = "L'identifiant du questionnaire est obligatoire")
    @Pattern(
            regexp = "^[a-fA-F0-9]{24}$",
            message = "L'identifiant du questionnaire doit être un ObjectId MongoDB valide"
    )
    @Schema(description = "Identifiant du questionnaire concerné", example = "660000000000000000000001")
    private String questionnaireId;

    @NotNull(message = "Les réponses sont obligatoires")
    @Valid
    @Schema(description = "Réponses soumises par le patient",
            example = "[{\"questionCode\": \"Q1\", \"value\": 4}, {\"questionCode\": \"Q2\", \"value\": \"Oui\"}, "
                    + "{\"questionCode\": \"Q3\", \"value\": \"Séjour bien organisé.\"}]")
    private List<@NotNull AnswerRequestDTO> answers;

}