package com.questionnairepatients.model.entity;

import com.questionnairepatients.model.enums.QuestionType;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Question imbriquée dans un questionnaire, avec les règles que sa réponse doit respecter.
 * Seuls les champs de règles correspondant au type de la question sont renseignés.
 */
@Getter
@Setter
public class Question {

    // identifiant stable utilisé par les réponses, par exemple Q1
    private String code;

    private String label;

    private QuestionType type;

    private boolean required;

    // règles d'une question de type INTEGER
    private Integer min;

    private Integer max;

    // valeurs autorisées d'une question de type SINGLE_CHOICE
    private List<String> options = new ArrayList<>();

    // règle d'une question de type TEXT
    private Integer maxLength;

}