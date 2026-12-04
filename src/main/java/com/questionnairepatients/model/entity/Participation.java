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
import java.util.ArrayList;
import java.util.List;

/**
 * Entité représentant les réponses d'un patient à un questionnaire.
 * Référence son patient et son questionnaire par identifiant et imbrique les réponses.
 * Les dates de soumission et de mise à jour sont renseignées automatiquement.
 */
@Document(collection = "participations")
@Getter
@Setter
public class Participation {

    @Id
    private String id;

    // stockés en ObjectId pour correspondre aux références du seed
    @Field(targetType = FieldType.OBJECT_ID)
    private String patientId;

    @Field(targetType = FieldType.OBJECT_ID)
    private String questionnaireId;

    @CreatedDate
    private Instant submittedAt;

    @LastModifiedDate
    private Instant updatedAt;

    private List<Answer> answers = new ArrayList<>();

}