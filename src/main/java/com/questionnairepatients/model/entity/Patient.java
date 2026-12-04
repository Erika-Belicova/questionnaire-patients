package com.questionnairepatients.model.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.time.Instant;

/**
 * Entité représentant un patient rattaché à un établissement.
 * Référence son établissement par identifiant.
 * Les dates de création et de mise à jour sont renseignées automatiquement.
 */
@Document(collection = "patients")
@Getter
@Setter
public class Patient {

    @Id
    private String id;

    private String firstName;

    private String lastName;

    private String service;

    // stocké en ObjectId pour correspondre à la référence du seed
    @Field(targetType = FieldType.OBJECT_ID)
    private String establishmentId;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

}