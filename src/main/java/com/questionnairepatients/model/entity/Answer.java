package com.questionnairepatients.model.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * Réponse imbriquée dans une participation, liée à sa question par le code de la question.
 * La valeur est un nombre ou un texte, selon le type de la question.
 */
@Getter
@Setter
public class Answer {

    private String questionCode;

    private Object value;

}