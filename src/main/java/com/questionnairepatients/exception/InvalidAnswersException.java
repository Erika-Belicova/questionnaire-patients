package com.questionnairepatients.exception;

import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Exception levée lorsque les réponses soumises ne respectent pas les règles du questionnaire.
 * Contient le problème trouvé pour chaque code de question, afin que le client
 * puisse tous les corriger en une fois.
 */
@Getter
public class InvalidAnswersException extends RuntimeException {

    // un message par code de question, par exemple Q1 -> "est obligatoire"
    private final Map<String, String> errors;

    public InvalidAnswersException(Map<String, String> errors) {
        // message pour les logs, par ex. "Réponses invalides : Q1 est obligatoire; Q3 ne doit pas dépasser 500 caractères"
        super("Réponses invalides : " + errors.entrySet().stream()
                .map(error -> error.getKey() + " " + error.getValue())
                .collect(Collectors.joining("; ")));

        // copie privée, dans l'ordre d'origine, pour que l'appelant ne puisse pas la modifier ensuite
        this.errors = new LinkedHashMap<>(errors);
    }

}