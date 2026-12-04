package com.questionnairepatients.dto.participation;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * DTO utilisé pour modifier une participation existante.
 * Contient uniquement les réponses à modifier : les autres sont conservées.
 */
@Data
@Schema(description = "Données nécessaires à la modification d'une participation")
public class ParticipationUpdateRequestDTO {

    @NotEmpty(message = "Au moins une réponse est requise")
    @Valid
    @Schema(description = "Réponses à modifier - une valeur null supprime une réponse facultative")
    private List<@NotNull AnswerRequestDTO> answers;

}