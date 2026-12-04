package com.questionnairepatients.repository;

import com.questionnairepatients.TestcontainersConfiguration;
import com.questionnairepatients.model.entity.Question;
import com.questionnairepatients.model.entity.Questionnaire;
import com.questionnairepatients.model.enums.QuestionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataMongoTest
@Import(TestcontainersConfiguration.class)
class QuestionnaireRepositoryTest {

    private static final String QUESTIONNAIRE_ID = "650000000000000000000010";

    @Autowired
    private QuestionnaireRepository questionnaireRepository;

    @AfterEach
    void tearDown() {
        // les tests MongoDB ne sont pas annulés automatiquement, d'où le nettoyage explicite
        questionnaireRepository.deleteAll();
    }

    @Test
    void findByIdShouldReturnQuestionnaireWithEmbeddedQuestions() {
        // arrange
        questionnaireRepository.save(createQuestionnaire());

        // act
        Questionnaire saved = questionnaireRepository.findById(QUESTIONNAIRE_ID).orElseThrow();

        // assert : le questionnaire et ses questions imbriquées sont relus à l'identique
        assertThat(saved.getTitle()).isEqualTo("Sortie d'hospitalisation");
        assertThat(saved.getVersion()).isEqualTo(1);

        assertThat(saved.getQuestions())
                .extracting(Question::getCode, Question::getType, Question::isRequired)
                .containsExactly(
                        tuple("Q1", QuestionType.INTEGER, true),
                        tuple("Q2", QuestionType.SINGLE_CHOICE, true),
                        tuple("Q3", QuestionType.TEXT, false)
                );

        // règles propres à chaque type de question
        assertThat(saved.getQuestions().get(0).getMin()).isEqualTo(1);
        assertThat(saved.getQuestions().get(0).getMax()).isEqualTo(5);
        assertThat(saved.getQuestions().get(1).getOptions()).containsExactly("Oui", "Non", "Partiellement");
        assertThat(saved.getQuestions().get(2).getMaxLength()).isEqualTo(500);
    }

    @Test
    void findByIdShouldReturnEmptyWhenQuestionnaireDoesNotExist() {
        // act
        Optional<Questionnaire> result = questionnaireRepository.findById("650000000000000000000099");

        // assert
        assertThat(result).isEmpty();
    }

    // mêmes questions et règles que le seed
    private Questionnaire createQuestionnaire() {
        Questionnaire questionnaire = new Questionnaire();
        questionnaire.setId(QUESTIONNAIRE_ID);
        questionnaire.setTitle("Sortie d'hospitalisation");
        questionnaire.setVersion(1);
        questionnaire.setQuestions(List.of(
                createQuestion("Q1", QuestionType.INTEGER, true, 1, 5, List.of(), null),
                createQuestion("Q2", QuestionType.SINGLE_CHOICE, true, null, null,
                        List.of("Oui", "Non", "Partiellement"), null),
                createQuestion("Q3", QuestionType.TEXT, false, null, null, List.of(), 500)
        ));

        return questionnaire;
    }

    private Question createQuestion(
            String code,
            QuestionType type,
            boolean required,
            Integer min,
            Integer max,
            List<String> options,
            Integer maxLength
    ) {
        Question question = new Question();
        question.setCode(code);
        question.setLabel("Question " + code);
        question.setType(type);
        question.setRequired(required);
        question.setMin(min);
        question.setMax(max);
        question.setOptions(options);
        question.setMaxLength(maxLength);

        return question;
    }

}