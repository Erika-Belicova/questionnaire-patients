package com.questionnairepatients.mapper;

import com.questionnairepatients.configuration.ModelMapperConfig;
import com.questionnairepatients.dto.participation.AnswerRequestDTO;
import com.questionnairepatients.dto.participation.AnswerResponseDTO;
import com.questionnairepatients.dto.participation.ParticipationRequestDTO;
import com.questionnairepatients.dto.participation.ParticipationResponseDTO;
import com.questionnairepatients.model.entity.Answer;
import com.questionnairepatients.model.entity.Participation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ParticipationMapperTest {

    private static final String PATIENT_ID = "670000000000000000000001";
    private static final String QUESTIONNAIRE_ID = "660000000000000000000001";

    private ParticipationMapper participationMapper;

    @BeforeEach
    void setUp() {
        ModelMapper modelMapper = new ModelMapperConfig().modelMapper();
        participationMapper = new ParticipationMapper(modelMapper);
    }

    @Test
    void toEntityShouldMapRequestDTOWithAnswers() {
        // arrange
        ParticipationRequestDTO requestDTO = createParticipationRequestDTO();

        // act
        Participation participation = participationMapper.toEntity(requestDTO);

        // assert
        assertThat(participation.getPatientId()).isEqualTo(requestDTO.getPatientId());
        assertThat(participation.getQuestionnaireId()).isEqualTo(requestDTO.getQuestionnaireId());

        assertThat(participation.getAnswers()).hasSize(2);
        assertThat(participation.getAnswers())
                .extracting(Answer::getQuestionCode)
                .containsExactly("Q1", "Q2");

        assertThat(participation.getAnswers())
                .extracting(Answer::getValue)
                .containsExactly(4, "Oui");

        // les champs générés ne doivent pas être repris de la requête
        assertThat(participation.getId()).isNull();
        assertThat(participation.getSubmittedAt()).isNull();
        assertThat(participation.getUpdatedAt()).isNull();
    }

    @Test
    void toResponseDTOShouldMapParticipationWithAnswers() {
        // arrange
        Participation participation = createParticipation();
        participation.setId("665f1a2b3c4d5e6f78901234");
        participation.setSubmittedAt(Instant.parse("2026-03-15T10:30:00Z"));
        participation.setUpdatedAt(Instant.parse("2026-03-16T09:00:00Z"));

        // act
        ParticipationResponseDTO responseDTO =
                participationMapper.toResponseDTO(participation);

        // assert
        assertThat(responseDTO.getId()).isEqualTo(participation.getId());
        assertThat(responseDTO.getPatientId()).isEqualTo(participation.getPatientId());
        assertThat(responseDTO.getQuestionnaireId()).isEqualTo(participation.getQuestionnaireId());
        assertThat(responseDTO.getSubmittedAt()).isEqualTo(participation.getSubmittedAt());
        assertThat(responseDTO.getUpdatedAt()).isEqualTo(participation.getUpdatedAt());

        assertThat(responseDTO.getAnswers()).hasSize(2);
        assertThat(responseDTO.getAnswers())
                .extracting(AnswerResponseDTO::getQuestionCode)
                .containsExactly("Q1", "Q2");

        assertThat(responseDTO.getAnswers())
                .extracting(AnswerResponseDTO::getValue)
                .containsExactly(4, "Oui");
    }

    @Test
    void toResponseDTOShouldReturnEmptyAnswersWhenEntityAnswersAreNull() {
        // arrange
        Participation participation = createParticipation();
        participation.setAnswers(null);

        // act
        ParticipationResponseDTO responseDTO =
                participationMapper.toResponseDTO(participation);

        // assert
        assertThat(responseDTO.getAnswers()).isEmpty();
    }

    @Test
    void toAnswerEntityShouldMapRequestDTO() {
        // arrange
        AnswerRequestDTO requestDTO = createAnswerRequestDTO("Q3", "Personnel très accueillant.");

        // act
        Answer answer = participationMapper.toAnswerEntity(requestDTO);

        // assert
        assertThat(answer.getQuestionCode()).isEqualTo(requestDTO.getQuestionCode());
        assertThat(answer.getValue()).isEqualTo(requestDTO.getValue());
    }

    // participation soumise avec Q1 et Q2, sans commentaire
    private ParticipationRequestDTO createParticipationRequestDTO() {
        ParticipationRequestDTO requestDTO = new ParticipationRequestDTO();
        requestDTO.setPatientId(PATIENT_ID);
        requestDTO.setQuestionnaireId(QUESTIONNAIRE_ID);
        requestDTO.setAnswers(List.of(
                createAnswerRequestDTO("Q1", 4),
                createAnswerRequestDTO("Q2", "Oui")
        ));

        return requestDTO;
    }

    // participation enregistrée avec Q1 et Q2, sans commentaire
    private Participation createParticipation() {
        Participation participation = new Participation();
        participation.setPatientId(PATIENT_ID);
        participation.setQuestionnaireId(QUESTIONNAIRE_ID);

        Answer firstAnswer = new Answer();
        firstAnswer.setQuestionCode("Q1");
        firstAnswer.setValue(4);

        Answer secondAnswer = new Answer();
        secondAnswer.setQuestionCode("Q2");
        secondAnswer.setValue("Oui");

        participation.setAnswers(List.of(firstAnswer, secondAnswer));

        return participation;
    }

    private AnswerRequestDTO createAnswerRequestDTO(String questionCode, Object value) {
        AnswerRequestDTO requestDTO = new AnswerRequestDTO();
        requestDTO.setQuestionCode(questionCode);
        requestDTO.setValue(value);

        return requestDTO;
    }

}