package com.questionnairepatients.validator;

import com.questionnairepatients.exception.InvalidAnswersException;
import com.questionnairepatients.model.entity.Answer;
import com.questionnairepatients.model.entity.Question;
import com.questionnairepatients.model.entity.Questionnaire;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Valide les réponses par rapport aux questions d'un questionnaire.
 * Les règles (plage de valeurs, choix autorisés, longueur maximale) sont lues
 * dans le questionnaire stocké en base, et non codées en dur ici.
 */
@Component
public class AnswerValidator {

    // vérifie les réponses et signale le problème trouvé pour chaque code de question
    public void validate(Questionnaire questionnaire, List<Answer> answers) {
        // toutes les erreurs sont collectées pour être renvoyées ensemble, dans l'ordre où elles sont trouvées
        Map<String, String> errors = new LinkedHashMap<>();

        Set<String> answeredCodes = checkAnswers(questionnaire, answers, errors);
        checkRequiredQuestions(questionnaire, answeredCodes, errors);

        // une seule exception, avec toutes les erreurs, pour que le client puisse tout corriger en une fois
        if (!errors.isEmpty()) {
            throw new InvalidAnswersException(errors);
        }
    }

    // vérifie chaque réponse et renvoie les codes des questions ayant reçu une réponse
    private Set<String> checkAnswers(Questionnaire questionnaire, List<Answer> answers, Map<String, String> errors) {
        // index des questions par code, pour retrouver la question de chaque réponse
        Map<String, Question> questionsByCode = questionnaire.getQuestions().stream()
                .collect(Collectors.toMap(Question::getCode, Function.identity()));

        Set<String> answeredCodes = new HashSet<>();

        // parcourt les réponses (une liste null est traitée comme vide) et retrouve la question de chacune
        for (Answer answer : answers == null ? List.<Answer>of() : answers) {
            String code = answer.getQuestionCode();
            Question question = questionsByCode.get(code);

            // code inconnu, puis doublon, sinon contrôle de la valeur
            if (question == null) {
                errors.putIfAbsent(String.valueOf(code), "ne correspond à aucune question de ce questionnaire");
            } else if (!answeredCodes.add(code)) {
                // doublon refusé : add renvoie false si le code est déjà présent
                errors.putIfAbsent(code, "a reçu plusieurs réponses");
            } else {
                checkValue(question, answer.getValue(), errors);
            }
        }

        return answeredCodes;
    }

    // vérifie que chaque question obligatoire a reçu une réponse
    private void checkRequiredQuestions(Questionnaire questionnaire, Set<String> answeredCodes, Map<String, String> errors) {
        for (Question question : questionnaire.getQuestions()) {
            if (question.isRequired() && !answeredCodes.contains(question.getCode())) {
                errors.putIfAbsent(question.getCode(), "est obligatoire");
            }
        }
    }

    // vérifie une valeur selon les règles du type de sa question
    private void checkValue(Question question, Object value, Map<String, String> errors) {
        if (value == null) {
            errors.put(question.getCode(), "doit avoir une valeur");
            return;
        }

        switch (question.getType()) {
            case INTEGER -> checkInteger(question, value, errors);
            case SINGLE_CHOICE -> checkChoice(question, value, errors);
            case TEXT -> checkText(question, value, errors);
        }
    }

    // vérifie un entier entre min et max : 4.5 et "4" sont refusés
    private void checkInteger(Question question, Object value, Map<String, String> errors) {
        if (!(value instanceof Integer number)
                || number < question.getMin() || number > question.getMax()) {
            errors.put(question.getCode(), "doit être un nombre entier entre "
                    + question.getMin() + " et " + question.getMax());
        }
    }

    // vérifie que la valeur fait partie des choix autorisés
    private void checkChoice(Question question, Object value, Map<String, String> errors) {
        if (!(value instanceof String choice) || !question.getOptions().contains(choice)) {
            errors.put(question.getCode(), "doit être l'une des valeurs suivantes : "
                    + String.join(", ", question.getOptions()));
        }
    }

    // vérifie un texte non vide, dans la limite de la longueur maximale
    private void checkText(Question question, Object value, Map<String, String> errors) {
        if (!(value instanceof String text) || text.isBlank()) {
            errors.put(question.getCode(), "doit être un texte non vide");
        } else if (text.length() > question.getMaxLength()) {
            errors.put(question.getCode(), "ne doit pas dépasser " + question.getMaxLength() + " caractères");
        }
    }

}