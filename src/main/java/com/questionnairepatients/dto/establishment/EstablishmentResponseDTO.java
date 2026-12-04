package com.questionnairepatients.dto.establishment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * DTO représentant un établissement renvoyé par l'API.
 * Expose les informations principales de l'établissement.
 */
@Data
@Schema(description = "Informations sur un établissement de santé")
public class EstablishmentResponseDTO {

    @Schema(description = "Identifiant de l'établissement", example = "650000000000000000000001")
    private String id;

    @Schema(description = "Nom de l'établissement", example = "Clinique des Tilleuls")
    private String name;

    @Schema(description = "Ville de l'établissement", example = "Toulouse")
    private String city;

}