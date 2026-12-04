package com.questionnairepatients.model.enums;

/**
 * Type de réponse attendu par une question du questionnaire.
 * Chaque type a ses propres règles de validation :
 * INTEGER (min, max), SINGLE_CHOICE (options), TEXT (maxLength).
 */
public enum QuestionType {
    INTEGER,
    SINGLE_CHOICE,
    TEXT
}