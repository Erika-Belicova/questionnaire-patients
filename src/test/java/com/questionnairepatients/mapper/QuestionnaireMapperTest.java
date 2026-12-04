package com.questionnairepatients.mapper;

import com.questionnairepatients.configuration.ModelMapperConfig;
import com.questionnairepatients.dto.questionnaire.QuestionResponseDTO;
import com.questionnairepatients.dto.questionnaire.QuestionnaireResponseDTO;
import com.questionnairepatients.model.entity.Question;
import com.questionnairepatients.model.entity.Questionnaire;
import com.questionnairepatients.model.enums.QuestionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class QuestionnaireMapperTest {

    private static final String QUESTIONNAIRE_ID = "660000000000000000000001";

    private QuestionnaireMapper questionnaireMapper;

    @BeforeEach
    void setUp() {
        ModelMapper modelMapper = new ModelMapperConfig().modelMapper();
        questionnaireMapper = new QuestionnaireMapper(modelMapper);
    }

    @Test
    void toResponseDTOShouldMapQuestionnaireWithQuestions() {
        // arrange
        Questionnaire questionnaire = createQuestionnaire();

        // act
        QuestionnaireResponseDTO responseDTO =
                questionnaireMapper.toResponseDTO(questionnaire);

        // assert
        assertThat(responseDTO.getId()).isEqualTo(questionnaire.getId());
        assertThat(responseDTO.getTitle()).isEqualTo(questionnaire.getTitle());
        assertThat(responseDTO.getVersion()).isEqualTo(questionnaire.getVersion());

        assertThat(responseDTO.getQuestions())
                .extracting(QuestionResponseDTO::getCode, QuestionResponseDTO::getLabel,
                        QuestionResponseDTO::getType, QuestionResponseDTO::isRequired)
                .containsExactly(
                        tuple("Q1", "Comment évaluez-vous la qualité de l’accueil dans le service ?",
                                QuestionType.INTEGER, true),
                        tuple("Q2", "Avez-vous reçu des informations claires sur votre traitement de sortie ?",
                                QuestionType.SINGLE_CHOICE, true),
                        tuple("Q3", "Avez-vous des remarques ou des suggestions ?",
                                QuestionType.TEXT, false)
                );

        // règles propres à chaque type de question
        assertThat(responseDTO.getQuestions().get(0).getMin()).isEqualTo(1);
        assertThat(responseDTO.getQuestions().get(0).getMax()).isEqualTo(5);
        assertThat(responseDTO.getQuestions().get(1).getOptions()).containsExactly("Oui", "Non", "Partiellement");
        assertThat(responseDTO.getQuestions().get(2).getMaxLength()).isEqualTo(500);
    }

    @Test
    void toResponseDTOShouldReturnEmptyQuestionsWhenEntityQuestionsAreNull() {
        // arrange
        Questionnaire questionnaire = createQuestionnaire();
        questionnaire.setQuestions(null);

        // act
        QuestionnaireResponseDTO responseDTO =
                questionnaireMapper.toResponseDTO(questionnaire);

        // assert
        assertThat(responseDTO.getQuestions()).isEmpty();
    }

    // même questionnaire que le seed
    private Questionnaire createQuestionnaire() {
        Questionnaire questionnaire = new Questionnaire();
        questionnaire.setId(QUESTIONNAIRE_ID);
        questionnaire.setTitle("Sortie d'hospitalisation");
        questionnaire.setVersion(1);
        questionnaire.setQuestions(List.of(
                createQuestion("Q1", "Comment évaluez-vous la qualité de l’accueil dans le service ?",
                        QuestionType.INTEGER, true, 1, 5, List.of(), null),
                createQuestion("Q2", "Avez-vous reçu des informations claires sur votre traitement de sortie ?",
                        QuestionType.SINGLE_CHOICE, true, null, null, List.of("Oui", "Non", "Partiellement"), null),
                createQuestion("Q3", "Avez-vous des remarques ou des suggestions ?",
                        QuestionType.TEXT, false, null, null, List.of(), 500)
        ));

        return questionnaire;
    }

    private Question createQuestion(
            String code,
            String label,
            QuestionType type,
            boolean required,
            Integer min,
            Integer max,
            List<String> options,
            Integer maxLength
    ) {
        Question question = new Question();
        question.setCode(code);
        question.setLabel(label);
        question.setType(type);
        question.setRequired(required);
        question.setMin(min);
        question.setMax(max);
        question.setOptions(options);
        question.setMaxLength(maxLength);

        return question;
    }

}