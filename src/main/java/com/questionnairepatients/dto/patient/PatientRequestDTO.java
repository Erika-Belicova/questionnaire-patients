package com.questionnairepatients.dto.patient;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DTO utilisé pour créer un patient.
 * Contient les informations personnelles du patient et la référence de son établissement.
 */
@Data
@Schema(description = "Données nécessaires à la création d'un patient")
public class PatientRequestDTO {

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères")
    @Schema(description = "Prénom du patient", example = "Jean")
    private String firstName;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
    @Schema(description = "Nom du patient", example = "Dupont")
    private String lastName;

    @NotBlank(message = "Le service est obligatoire")
    @Size(max = 100, message = "Le service ne doit pas dépasser 100 caractères")
    @Schema(description = "Service hospitalier du patient", example = "Cardiologie")
    private String service;

    @NotBlank(message = "L'identifiant de l'établissement est obligatoire")
    @Pattern(
            regexp = "^[a-fA-F0-9]{24}$",
            message = "L'identifiant de l'établissement doit être un ObjectId MongoDB valide"
    )
    @Schema(description = "Identifiant de l'établissement du patient", example = "650000000000000000000001")
    private String establishmentId;

}