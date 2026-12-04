package com.questionnairepatients.controller;

import com.questionnairepatients.dto.common.ApiErrorResponseDTO;
import com.questionnairepatients.dto.patient.PatientRequestDTO;
import com.questionnairepatients.dto.patient.PatientResponseDTO;
import com.questionnairepatients.dto.patient.PatientUpdateRequestDTO;
import com.questionnairepatients.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.jspecify.annotations.NonNull;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * Contrôleur REST de gestion des patients.
 * Expose les routes de création, consultation, modification et suppression des patients.
 */
@RestController
@RequestMapping("/patients")
@Tag(name = "Patients", description = "Gestion des patients")
@Validated
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    // crée un patient
    @PostMapping
    @Operation(summary = "Créer un patient", description = "Crée un patient rattaché à un établissement de santé.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Patient créé"),
            @ApiResponse(responseCode = "400", description = "Données du patient invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Établissement introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull PatientResponseDTO> createPatient(
            @Valid @RequestBody PatientRequestDTO requestDTO) {
        PatientResponseDTO response = patientService.createPatient(requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // liste les patients avec pagination et filtres facultatifs, triés par nom par défaut
    @GetMapping
    @Operation(summary = "Lister les patients", description = "Renvoie les patients, filtrables par établissement, service et nom.")
    @ApiResponse(responseCode = "200", description = "Liste des patients")
    public ResponseEntity<@NonNull Page<@NonNull PatientResponseDTO>> getPatients(
            @Parameter(description = "Identifiant de l'établissement",
                    schema = @Schema(type = "string", example = "650000000000000000000001"))
            @RequestParam(required = false) String establishmentId,
            @Parameter(description = "Service hospitalier (correspondance exacte)", example = "Cardiologie")
            @RequestParam(required = false) String service,
            @Parameter(description = "Recherche partielle sur le nom ou le prénom, insensible à la casse", example = "mar")
            @RequestParam(required = false) String name,
            @ParameterObject @PageableDefault(size = 20, sort = {"lastName", "firstName"}) Pageable pageable) {

        Page<@NonNull PatientResponseDTO> response =
                patientService.getPatients(establishmentId, service, name, pageable);

        return ResponseEntity.ok(response);
    }

    // consulte un patient à partir de son identifiant
    @GetMapping("/{id}")
    @Operation(summary = "Consulter un patient", description = "Renvoie un patient à partir de son identifiant.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient trouvé"),
            @ApiResponse(responseCode = "404", description = "Patient introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull PatientResponseDTO> getPatientById(
            @Parameter(description = "Identifiant du patient",
                    schema = @Schema(type = "string", example = "670000000000000000000001"))
            @PathVariable String id) {
        return ResponseEntity.ok(patientService.getPatientById(id));
    }

    // modifie un patient existant
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un patient", description = "Remplace les informations d'un patient existant.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient modifié"),
            @ApiResponse(responseCode = "400", description = "Données du patient invalides",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Patient ou établissement introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull PatientResponseDTO> updatePatient(
            @Parameter(description = "Identifiant du patient",
                    schema = @Schema(type = "string", example = "670000000000000000000001"))
            @PathVariable String id,
            @Valid @RequestBody PatientUpdateRequestDTO requestDTO) {
        return ResponseEntity.ok(patientService.updatePatient(id, requestDTO));
    }

    // supprime un patient s'il n'a aucune participation
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un patient", description = "Supprime un patient qui n'a aucune participation.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Patient supprimé"),
            @ApiResponse(responseCode = "404", description = "Patient introuvable",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "Le patient a des participations enregistrées",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    public ResponseEntity<@NonNull Void> deletePatient(
            @Parameter(description = "Identifiant du patient ; dans le seed, 670000000000000000000005 (Moreau) "
                    + "n'a aucune participation, 670000000000000000000001 (Martin) en a",
                    schema = @Schema(type = "string", example = "670000000000000000000005"))
            @PathVariable String id) {
        patientService.deletePatient(id);
        return ResponseEntity.noContent().build();
    }

}