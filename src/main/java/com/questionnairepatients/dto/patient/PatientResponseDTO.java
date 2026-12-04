package com.questionnairepatients.dto.patient;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.Instant;

/**
 * DTO représentant un patient renvoyé par l'API.
 * Expose les informations du patient et la référence de son établissement.
 */
@Data
@Schema(description = "Informations sur un patient")
public class PatientResponseDTO {

    @Schema(description = "Identifiant du patient", example = "670000000000000000000001")
    private String id;

    @Schema(description = "Prénom du patient", example = "Camille")
    private String firstName;

    @Schema(description = "Nom du patient", example = "Martin")
    private String lastName;

    @Schema(description = "Service hospitalier du patient", example = "Cardiologie")
    private String service;

    @Schema(description = "Identifiant de l'établissement du patient", example = "650000000000000000000001")
    private String establishmentId;

    @Schema(description = "Date et heure de création du patient")
    private Instant createdAt;

    @Schema(description = "Date et heure de la dernière mise à jour du patient")
    private Instant updatedAt;

}