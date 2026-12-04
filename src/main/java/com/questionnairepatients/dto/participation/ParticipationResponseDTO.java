package com.questionnairepatients.dto.participation;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.Instant;
import java.util.List;

/**
 * DTO représentant une participation renvoyée par l'API.
 * Expose les références de la participation, ses dates et les réponses soumises.
 */
@Data
@Schema(description = "Informations sur la participation d'un patient")
public class ParticipationResponseDTO {

    @Schema(description = "Identifiant de la participation", example = "665f1a2b3c4d5e6f78901234")
    private String id;

    @Schema(description = "Identifiant du patient", example = "670000000000000000000001")
    private String patientId;

    @Schema(description = "Identifiant du questionnaire concerné", example = "660000000000000000000001")
    private String questionnaireId;

    @Schema(description = "Date et heure de soumission de la participation")
    private Instant submittedAt;

    @Schema(description = "Date et heure de la dernière mise à jour de la participation")
    private Instant updatedAt;

    @Schema(description = "Réponses soumises par le patient")
    private List<AnswerResponseDTO> answers;

}