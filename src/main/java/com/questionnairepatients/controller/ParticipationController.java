package com.questionnairepatients.controller;

import com.questionnairepatients.dto.common.ApiErrorResponseDTO;
import com.questionnairepatients.dto.participation.ParticipationRequestDTO;
import com.questionnairepatients.dto.participation.ParticipationResponseDTO;
import com.questionnairepatients.dto.participation.ParticipationUpdateRequestDTO;
import com.questionnairepatients.service.ParticipationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Contrôleur REST de gestion des participations au questionnaire.
 * Expose les routes de création, consultation, modification et suppression des participations,
 * ainsi que la consultation des réponses d'un patient.
 */
@RestController
@Validated
@Tag(name = "Participations", description = "Gestion des participations et exploitation des réponses")
public class ParticipationController {

    private final ParticipationService participationService;

    public ParticipationController(ParticipationService participationService) {
        this.participationService = participationService;
    }

    // enregistre les réponses d'un patient au questionnaire
    @PostMapping("/participations")
    @Operation(summary = "Créer une participation", description = "Enregistre les réponses d'un patient au questionnaire.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Participation créée"),
            @ApiResponse(responseCode = "400", description = "Données de la participation ou réponses invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Patient ou questionnaire introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull ParticipationResponseDTO> createParticipation(
            @Valid @RequestBody ParticipationRequestDTO requestDTO) {
        ParticipationResponseDTO response = participationService.createParticipation(requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // consulte une participation à partir de son identifiant
    @GetMapping("/participations/{id}")
    @Operation(summary = "Consulter une participation", description = "Renvoie une participation à partir de son identifiant.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Participation trouvée"),
            @ApiResponse(responseCode = "404", description = "Participation introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull ParticipationResponseDTO> getParticipationById(
            @Parameter(description = "Identifiant de la participation, renvoyé à sa création "
                    + "ou par la consultation des réponses d'un patient")
            @PathVariable String id) {
        return ResponseEntity.ok(participationService.getParticipationById(id));
    }

    // modifie une ou plusieurs réponses d'une participation
    @PatchMapping("/participations/{id}")
    @Operation(
            summary = "Modifier une participation",
            description = "Modifie une ou plusieurs réponses. Les réponses non envoyées sont conservées. "
                    + "Une valeur null supprime une réponse facultative."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Participation modifiée"),
            @ApiResponse(responseCode = "400", description = "Réponses invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Participation ou questionnaire introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull ParticipationResponseDTO> updateParticipation(
            @Parameter(description = "Identifiant de la participation")
            @PathVariable String id,
            @Valid @RequestBody ParticipationUpdateRequestDTO requestDTO) {
        return ResponseEntity.ok(participationService.updateParticipation(id, requestDTO));
    }

    // supprime une participation
    @DeleteMapping("/participations/{id}")
    @Operation(summary = "Supprimer une participation", description = "Supprime une participation existante.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Participation supprimée"),
            @ApiResponse(responseCode = "404", description = "Participation introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull Void> deleteParticipation(
            @Parameter(description = "Identifiant de la participation")
            @PathVariable String id) {
        participationService.deleteParticipation(id);
        return ResponseEntity.noContent().build();
    }

    // consulte les réponses d'un patient, des plus récentes aux plus anciennes
    @GetMapping("/patients/{id}/reponses")
    @Operation(
            summary = "Consulter les réponses d'un patient",
            description = "Renvoie toutes les participations d'un patient, des plus récentes aux plus anciennes."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réponses du patient"),
            @ApiResponse(responseCode = "404", description = "Patient introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull List<@NonNull ParticipationResponseDTO>> getPatientAnswers(
            @Parameter(description = "Identifiant du patient",
                    schema = @Schema(type = "string", example = "670000000000000000000001"))
            @PathVariable String id) {
        return ResponseEntity.ok(participationService.getPatientAnswers(id));
    }

}