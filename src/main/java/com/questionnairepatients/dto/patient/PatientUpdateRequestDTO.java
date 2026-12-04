package com.questionnairepatients.dto.patient;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DTO utilisé pour modifier un patient existant.
 * Contient toutes les informations du patient, qui remplacent les valeurs existantes.
 */
@Data
@Schema(description = "Données nécessaires à la modification d'un patient")
public class PatientUpdateRequestDTO {

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères")
    @Schema(description = "Prénom du patient", example = "Camille")
    private String firstName;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
    @Schema(description = "Nom du patient", example = "Martin")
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