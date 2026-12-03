package com.questionnairepatients.validator;

import com.questionnairepatients.exception.InvalidAnswersException;
import com.questionnairepatients.model.entity.Answer;
import com.questionnairepatients.model.entity.Question;
import com.questionnairepatients.model.entity.Questionnaire;
import com.questionnairepatients.model.enums.QuestionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AnswerValidatorTest {

    private AnswerValidator validator;
    private Questionnaire questionnaire;

    @BeforeEach
    void setUp() {
        validator = new AnswerValidator();
        questionnaire = buildQuestionnaire();
    }

    // réponses valides

    @Test
    void validateShouldAcceptAnswersWhenAllRulesAreRespected() {
        // arrange
        List<Answer> answers = validAnswers();
        answers.add(answer("Q3", "Personnel très accueillant."));

        // act & assert
        assertDoesNotThrow(() -> validator.validate(questionnaire, answers));
    }

    @Test
    void validateShouldAcceptAnswersWhenOptionalQuestionIsOmitted() {
        // act & assert : Q3 est facultative
        assertDoesNotThrow(() -> validator.validate(questionnaire, validAnswers()));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5})
    void validateShouldAcceptRatingsAtTheLimits(int rating) {
        // arrange
        List<Answer> answers = List.of(answer("Q1", rating), answer("Q2", "Non"));

        // act & assert
        assertDoesNotThrow(() -> validator.validate(questionnaire, answers));
    }

    @Test
    void validateShouldAcceptCommentOfExactlyMaximumLength() {
        // arrange
        List<Answer> answers = validAnswers();
        answers.add(answer("Q3", "a".repeat(500)));

        // act & assert
        assertDoesNotThrow(() -> validator.validate(questionnaire, answers));
    }

    // questions obligatoires

    @Test
    void validateShouldRejectWhenRequiredQuestionIsMissing() {
        // arrange : Q1 n'a pas de réponse
        List<Answer> answers = List.of(answer("Q2", "Oui"));

        // act & assert
        assertThat(errorsFor(answers)).containsOnly(entry("Q1", "est obligatoire"));
    }

    @Test
    void validateShouldRejectWhenThereAreNoAnswers() {
        // act & assert
        assertThat(errorsFor(null)).containsOnly(
                entry("Q1", "est obligatoire"),
                entry("Q2", "est obligatoire")
        );
    }

    @Test
    void validateShouldRejectWhenAnswerListIsEmpty() {
        // arrange
        List<Answer> answers = List.of();

        // act & assert
        assertThat(errorsFor(answers)).containsOnly(
                entry("Q1", "est obligatoire"),
                entry("Q2", "est obligatoire")
        );
    }

    @Test
    void validateShouldRejectWhenValueIsNull() {
        // arrange
        List<Answer> answers = List.of(answer("Q1", null), answer("Q2", "Oui"));

        // act & assert
        assertThat(errorsFor(answers)).containsOnly(entry("Q1", "doit avoir une valeur"));
    }

    // Q1 : nombre entier de 1 à 5

    @ParameterizedTest
    @MethodSource("invalidRatings")
    void validateShouldRejectRatingThatIsNotAWholeNumberBetweenOneAndFive(Object rating) {
        // arrange
        List<Answer> answers = List.of(answer("Q1", rating), answer("Q2", "Oui"));

        // act & assert
        assertThat(errorsFor(answers))
                .containsOnly(entry("Q1", "doit être un nombre entier entre 1 et 5"));
    }

    static Stream<Object> invalidRatings() {
        return Stream.of(0, 6, -1, 4.5, "4", true);
    }

    // Q2 : choix unique

    @ParameterizedTest
    @MethodSource("invalidChoices")
    void validateShouldRejectChoiceThatIsNotAnAllowedOption(Object choice) {
        // arrange
        List<Answer> answers = List.of(answer("Q1", 4), answer("Q2", choice));

        // act & assert
        assertThat(errorsFor(answers))
                .containsOnly(entry("Q2", "doit être l'une des valeurs suivantes : Oui, Non, Partiellement"));
    }

    static Stream<Object> invalidChoices() {
        // la correspondance est exacte, donc "oui" est refusé
        return Stream.of("oui", "Peut-être", "", 1);
    }

    // Q3 : texte libre, 500 caractères maximum

    @Test
    void validateShouldRejectCommentLongerThanMaximumLength() {
        // arrange
        List<Answer> answers = validAnswers();
        answers.add(answer("Q3", "a".repeat(501)));

        // act & assert
        assertThat(errorsFor(answers)).containsOnly(entry("Q3", "ne doit pas dépasser 500 caractères"));
    }

    @ParameterizedTest
    @MethodSource("invalidComments")
    void validateShouldRejectCommentThatIsNotANonBlankText(Object comment) {
        // arrange : un commentaire vide ou non textuel est refusé ; sans commentaire, Q3 doit simplement être omise
        List<Answer> answers = validAnswers();
        answers.add(answer("Q3", comment));

        // act & assert
        assertThat(errorsFor(answers)).containsOnly(entry("Q3", "doit être un texte non vide"));
    }

    static Stream<Object> invalidComments() {
        return Stream.of("   ", "", 123);
    }

    // structure des réponses

    @Test
    void validateShouldRejectUnknownQuestion() {
        // arrange
        List<Answer> answers = validAnswers();
        answers.add(answer("Q9", "texte"));

        // act & assert
        assertThat(errorsFor(answers)).containsOnly(entry("Q9", "ne correspond à aucune question de ce questionnaire"));
    }

    @Test
    void validateShouldRejectQuestionAnsweredTwice() {
        // arrange
        List<Answer> answers = validAnswers();
        answers.add(answer("Q1", 5));

        // act & assert
        assertThat(errorsFor(answers)).containsOnly(entry("Q1", "a reçu plusieurs réponses"));
    }

    @Test
    void validateShouldReportAllErrorsTogether() {
        // arrange : Q1 hors limites, Q2 manquante, Q3 trop longue
        List<Answer> answers = List.of(answer("Q1", 9), answer("Q3", "a".repeat(501)));

        // act & assert
        assertThat(errorsFor(answers)).containsOnly(
                entry("Q1", "doit être un nombre entier entre 1 et 5"),
                entry("Q3", "ne doit pas dépasser 500 caractères"),
                entry("Q2", "est obligatoire")
        );
    }

    // utilitaires

    // exécute la validation et renvoie les erreurs signalées, par code de question
    private Map<String, String> errorsFor(List<Answer> answers) {
        InvalidAnswersException exception = assertThrows(
                InvalidAnswersException.class,
                () -> validator.validate(questionnaire, answers)
        );

        return exception.getErrors();
    }

    // un ensemble de réponses valides, sans le commentaire facultatif
    private List<Answer> validAnswers() {
        return new ArrayList<>(List.of(answer("Q1", 4), answer("Q2", "Oui")));
    }

    private Answer answer(String questionCode, Object value) {
        Answer answer = new Answer();
        answer.setQuestionCode(questionCode);
        answer.setValue(value);

        return answer;
    }

    // mêmes questions et règles que le seed
    private Questionnaire buildQuestionnaire() {
        Question rating = new Question();
        rating.setCode("Q1");
        rating.setType(QuestionType.INTEGER);
        rating.setRequired(true);
        rating.setMin(1);
        rating.setMax(5);

        Question information = new Question();
        information.setCode("Q2");
        information.setType(QuestionType.SINGLE_CHOICE);
        information.setRequired(true);
        information.setOptions(List.of("Oui", "Non", "Partiellement"));

        Question comment = new Question();
        comment.setCode("Q3");
        comment.setType(QuestionType.TEXT);
        comment.setRequired(false);
        comment.setMaxLength(500);

        Questionnaire result = new Questionnaire();
        result.setQuestions(List.of(rating, information, comment));

        return result;
    }

}