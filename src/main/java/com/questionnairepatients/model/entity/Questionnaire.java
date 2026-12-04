package com.questionnairepatients.model.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Entité représentant une version d'un questionnaire, avec ses questions imbriquées.
 */
@Document(collection = "questionnaires")
@Getter
@Setter
public class Questionnaire {

    @Id
    private String id;

    private String title;

    // si le questionnaire évolue, les participations pourront rester liées à leur version d'origine
    private Integer version;

    private List<Question> questions = new ArrayList<>();

}