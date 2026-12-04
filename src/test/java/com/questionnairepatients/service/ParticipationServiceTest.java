package com.questionnairepatients.service;

import com.questionnairepatients.dto.participation.AnswerRequestDTO;
import com.questionnairepatients.dto.participation.ParticipationRequestDTO;
import com.questionnairepatients.dto.participation.ParticipationResponseDTO;
import com.questionnairepatients.dto.participation.ParticipationUpdateRequestDTO;
import com.questionnairepatients.exception.InvalidAnswersException;
import com.questionnairepatients.exception.ResourceNotFoundException;
import com.questionnairepatients.mapper.ParticipationMapper;
import com.questionnairepatients.model.entity.Answer;
import com.questionnairepatients.model.entity.Participation;
import com.questionnairepatients.model.entity.Questionnaire;
import com.questionnairepatients.repository.ParticipationRepository;
import com.questionnairepatients.repository.PatientRepository;
import com.questionnairepatients.repository.QuestionnaireRepository;
import com.questionnairepatients.validator.AnswerValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParticipationServiceTest {

    private static final String PATIENT_ID = "670000000000000000000001";
    private static final String QUESTIONNAIRE_ID = "660000000000000000000001";
    private static final String PARTICIPATION_ID = "665f1a2b3c4d5e6f78901234";
    private static final String COMMENT = "Personnel très accueillant.";

    @Mock
    private ParticipationRepository participationRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private QuestionnaireRepository questionnaireRepository;

    @Mock
    private ParticipationMapper participationMapper;

    @Mock
    private AnswerValidator answerValidator;

    @InjectMocks
    private ParticipationService participationService;

    // création

    @Test
    void createParticipationShouldSaveParticipationWhenAnswersAreValid() {
        // arrange
        ParticipationRequestDTO requestDTO = createRequest();
        Participation participation = participationWith(answer("Q1", 4), answer("Q2", "Oui"));
        Questionnaire questionnaire = new Questionnaire();
        ParticipationResponseDTO responseDTO = new ParticipationResponseDTO();

        when(patientRepository.existsById(PATIENT_ID)).thenReturn(true);
        when(questionnaireRepository.findById(QUESTIONNAIRE_ID)).thenReturn(Optional.of(questionnaire));
        when(participationMapper.toEntity(requestDTO)).thenReturn(participation);
        when(participationRepository.save(participation)).thenReturn(participation);
        when(participationMapper.toResponseDTO(participation)).thenReturn(responseDTO);

        // act
        ParticipationResponseDTO result = participationService.createParticipation(requestDTO);

        // assert : les réponses sont validées avant l'enregistrement
        assertThat(result).isSameAs(responseDTO);
        verify(answerValidator).validate(questionnaire, participation.getAnswers());
    }

    @Test
    void createParticipationShouldThrowExceptionWhenPatientDoesNotExist() {
        // arrange
        when(patientRepository.existsById(PATIENT_ID)).thenReturn(false);

        // act & assert
        assertThatThrownBy(() -> participationService.createParticipation(createRequest()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Patient introuvable avec l'identifiant : " + PATIENT_ID);

        verifyNoInteractions(questionnaireRepository);
        verify(participationRepository, never()).save(any());
    }

    @Test
    void createParticipationShouldThrowExceptionWhenQuestionnaireDoesNotExist() {
        // arrange
        when(patientRepository.existsById(PATIENT_ID)).thenReturn(true);
        when(questionnaireRepository.findById(QUESTIONNAIRE_ID)).thenReturn(Optional.empty());

        // act & assert
        assertThatThrownBy(() -> participationService.createParticipation(createRequest()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Questionnaire introuvable avec l'identifiant : " + QUESTIONNAIRE_ID);

        verify(participationRepository, never()).save(any());
    }

    @Test
    void createParticipationShouldNotSaveWhenAnswersAreInvalid() {
        // arrange
        ParticipationRequestDTO requestDTO = createRequest();
        Participation participation = participationWith(answer("Q2", "Oui"));
        Questionnaire questionnaire = new Questionnaire();

        when(patientRepository.existsById(PATIENT_ID)).thenReturn(true);
        when(questionnaireRepository.findById(QUESTIONNAIRE_ID)).thenReturn(Optional.of(questionnaire));
        when(participationMapper.toEntity(requestDTO)).thenReturn(participation);
        doThrow(new InvalidAnswersException(Map.of("Q1", "est obligatoire")))
                .when(answerValidator).validate(questionnaire, participation.getAnswers());

        // act & assert
        assertThatThrownBy(() -> participationService.createParticipation(requestDTO))
                .isInstanceOf(InvalidAnswersException.class);

        verify(participationRepository, never()).save(any());
    }

    // consultation

    @Test
    void getParticipationByIdShouldReturnParticipationWhenItExists() {
        // arrange
        Participation participation = participationWith(answer("Q1", 4), answer("Q2", "Oui"));
        ParticipationResponseDTO responseDTO = new ParticipationResponseDTO();

        when(participationRepository.findById(PARTICIPATION_ID)).thenReturn(Optional.of(participation));
        when(participationMapper.toResponseDTO(participation)).thenReturn(responseDTO);

        // act
        ParticipationResponseDTO result = participationService.getParticipationById(PARTICIPATION_ID);

        // assert
        assertThat(result).isSameAs(responseDTO);
    }

    @Test
    void getParticipationByIdShouldThrowExceptionWhenItDoesNotExist() {
        // arrange
        when(participationRepository.findById(PARTICIPATION_ID)).thenReturn(Optional.empty());

        // act & assert
        assertThatThrownBy(() -> participationService.getParticipationById(PARTICIPATION_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Participation introuvable avec l'identifiant : " + PARTICIPATION_ID);
    }

    // modification partielle

    @Test
    void updateParticipationShouldReplaceOnlySubmittedAnswers() {
        // arrange : seule Q1 est envoyée
        Participation participation = participationWith(
                answer("Q1", 4),
                answer("Q2", "Oui"),
                answer("Q3", COMMENT)
        );
        stubSuccessfulUpdate(participation);
        stubAnswerConversion();

        // act
        participationService.updateParticipation(PARTICIPATION_ID, updateRequest(answerRequest("Q1", 5)));

        // assert : Q1 est remplacée, Q2 et Q3 sont conservées
        assertThat(participation.getAnswers())
                .extracting(Answer::getQuestionCode, Answer::getValue)
                .containsExactly(tuple("Q1", 5), tuple("Q2", "Oui"), tuple("Q3", COMMENT));
        verify(participationRepository).save(participation);
    }

    @Test
    void updateParticipationShouldAddAnswerNotGivenYet() {
        // arrange : la participation n'a pas encore de commentaire
        Participation participation = participationWith(answer("Q1", 4), answer("Q2", "Oui"));
        stubSuccessfulUpdate(participation);
        stubAnswerConversion();

        // act
        participationService.updateParticipation(PARTICIPATION_ID, updateRequest(answerRequest("Q3", COMMENT)));

        // assert
        assertThat(participation.getAnswers())
                .extracting(Answer::getQuestionCode, Answer::getValue)
                .containsExactly(tuple("Q1", 4), tuple("Q2", "Oui"), tuple("Q3", COMMENT));
    }

    @Test
    void updateParticipationShouldRemoveAnswerWhenValueIsNull() {
        // arrange : une valeur null supprime le commentaire
        Participation participation = participationWith(
                answer("Q1", 4),
                answer("Q2", "Oui"),
                answer("Q3", COMMENT)
        );
        stubSuccessfulUpdate(participation);

        // act
        participationService.updateParticipation(PARTICIPATION_ID, updateRequest(answerRequest("Q3", null)));

        // assert
        assertThat(participation.getAnswers())
                .extracting(Answer::getQuestionCode)
                .containsExactly("Q1", "Q2");
    }

    @Test
    void updateParticipationShouldValidateMergedAnswers() {
        // arrange
        Participation participation = participationWith(answer("Q1", 4), answer("Q2", "Oui"));
        Questionnaire questionnaire = stubSuccessfulUpdate(participation);
        stubAnswerConversion();

        // act
        participationService.updateParticipation(PARTICIPATION_ID, updateRequest(answerRequest("Q1", 5)));

        // assert : la validation porte sur le résultat complet de la fusion, pas seulement sur Q1
        verify(answerValidator).validate(questionnaire, participation.getAnswers());
        assertThat(participation.getAnswers()).hasSize(2);
    }

    @Test
    void updateParticipationShouldRejectQuestionSubmittedTwice() {
        // arrange
        Participation participation = participationWith(answer("Q1", 4), answer("Q2", "Oui"));

        when(participationRepository.findById(PARTICIPATION_ID)).thenReturn(Optional.of(participation));
        when(questionnaireRepository.findById(QUESTIONNAIRE_ID)).thenReturn(Optional.of(new Questionnaire()));

        ParticipationUpdateRequestDTO requestDTO = updateRequest(answerRequest("Q1", 5), answerRequest("Q1", 3));

        // act & assert
        assertThatThrownBy(() -> participationService.updateParticipation(PARTICIPATION_ID, requestDTO))
                .isInstanceOf(InvalidAnswersException.class)
                .satisfies(exception -> assertThat(((InvalidAnswersException) exception).getErrors())
                        .containsEntry("Q1", "a reçu plusieurs réponses"));

        verifyNoInteractions(answerValidator);
        verify(participationRepository, never()).save(any());
    }

    @Test
    void updateParticipationShouldNotSaveWhenMergedAnswersAreInvalid() {
        // arrange : suppression d'une réponse obligatoire
        Participation participation = participationWith(answer("Q1", 4), answer("Q2", "Oui"));

        when(participationRepository.findById(PARTICIPATION_ID)).thenReturn(Optional.of(participation));
        when(questionnaireRepository.findById(QUESTIONNAIRE_ID)).thenReturn(Optional.of(new Questionnaire()));
        doThrow(new InvalidAnswersException(Map.of("Q2", "est obligatoire")))
                .when(answerValidator).validate(any(Questionnaire.class), anyList());

        // act & assert
        assertThatThrownBy(() -> participationService.updateParticipation(
                PARTICIPATION_ID, updateRequest(answerRequest("Q2", null))))
                .isInstanceOf(InvalidAnswersException.class);

        verify(participationRepository, never()).save(any());
    }

    @Test
    void updateParticipationShouldThrowExceptionWhenParticipationDoesNotExist() {
        // arrange
        when(participationRepository.findById(PARTICIPATION_ID)).thenReturn(Optional.empty());

        // act & assert
        assertThatThrownBy(() -> participationService.updateParticipation(
                PARTICIPATION_ID, updateRequest(answerRequest("Q1", 5))))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(questionnaireRepository);
        verify(participationRepository, never()).save(any());
    }

    // suppression

    @Test
    void deleteParticipationShouldDeleteExistingParticipation() {
        // arrange
        Participation participation = participationWith(answer("Q1", 4), answer("Q2", "Oui"));
        when(participationRepository.findById(PARTICIPATION_ID)).thenReturn(Optional.of(participation));

        // act
        participationService.deleteParticipation(PARTICIPATION_ID);

        // assert
        verify(participationRepository).delete(participation);
    }

    @Test
    void deleteParticipationShouldThrowExceptionWhenItDoesNotExist() {
        // arrange
        when(participationRepository.findById(PARTICIPATION_ID)).thenReturn(Optional.empty());

        // act & assert
        assertThatThrownBy(() -> participationService.deleteParticipation(PARTICIPATION_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(participationRepository, never()).delete(any(Participation.class));
    }

    // réponses d'un patient

    @Test
    void getPatientAnswersShouldReturnPatientParticipations() {
        // arrange
        Participation participation = participationWith(answer("Q1", 4), answer("Q2", "Oui"));
        ParticipationResponseDTO responseDTO = new ParticipationResponseDTO();

        when(patientRepository.existsById(PATIENT_ID)).thenReturn(true);
        when(participationRepository.findByPatientIdOrderBySubmittedAtDesc(PATIENT_ID)).thenReturn(List.of(participation));
        when(participationMapper.toResponseDTO(participation)).thenReturn(responseDTO);

        // act
        List<ParticipationResponseDTO> result = participationService.getPatientAnswers(PATIENT_ID);

        // assert
        assertThat(result).containsExactly(responseDTO);
    }

    @Test
    void getPatientAnswersShouldThrowExceptionWhenPatientDoesNotExist() {
        // arrange
        when(patientRepository.existsById(PATIENT_ID)).thenReturn(false);

        // act & assert
        assertThatThrownBy(() -> participationService.getPatientAnswers(PATIENT_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Patient introuvable avec l'identifiant : " + PATIENT_ID);

        verifyNoInteractions(participationRepository);
    }

    // utilitaires

    // simule une modification réussie et renvoie le questionnaire utilisé pour la validation
    private Questionnaire stubSuccessfulUpdate(Participation participation) {
        Questionnaire questionnaire = new Questionnaire();

        when(participationRepository.findById(PARTICIPATION_ID)).thenReturn(Optional.of(participation));
        when(questionnaireRepository.findById(QUESTIONNAIRE_ID)).thenReturn(Optional.of(questionnaire));
        when(participationRepository.save(participation)).thenReturn(participation);
        when(participationMapper.toResponseDTO(participation)).thenReturn(new ParticipationResponseDTO());

        return questionnaire;
    }

    // le mapper simulé convertit chaque réponse envoyée en entité Answer de même contenu
    private void stubAnswerConversion() {
        when(participationMapper.toAnswerEntity(any(AnswerRequestDTO.class)))
                .thenAnswer(invocation -> {
                    AnswerRequestDTO answerDTO = invocation.getArgument(0);
                    return answer(answerDTO.getQuestionCode(), answerDTO.getValue());
                });
    }

    // participation soumise avec Q1 et Q2, sans commentaire
    private ParticipationRequestDTO createRequest() {
        ParticipationRequestDTO requestDTO = new ParticipationRequestDTO();
        requestDTO.setPatientId(PATIENT_ID);
        requestDTO.setQuestionnaireId(QUESTIONNAIRE_ID);
        requestDTO.setAnswers(List.of(answerRequest("Q1", 4), answerRequest("Q2", "Oui")));

        return requestDTO;
    }

    private ParticipationUpdateRequestDTO updateRequest(AnswerRequestDTO... answers) {
        ParticipationUpdateRequestDTO requestDTO = new ParticipationUpdateRequestDTO();
        requestDTO.setAnswers(Arrays.asList(answers));

        return requestDTO;
    }

    // participation enregistrée du patient Martin, avec les réponses données
    private Participation participationWith(Answer... answers) {
        Participation participation = new Participation();
        participation.setId(PARTICIPATION_ID);
        participation.setPatientId(PATIENT_ID);
        participation.setQuestionnaireId(QUESTIONNAIRE_ID);
        participation.setAnswers(new ArrayList<>(Arrays.asList(answers)));

        return participation;
    }

    private AnswerRequestDTO answerRequest(String questionCode, Object value) {
        AnswerRequestDTO answerDTO = new AnswerRequestDTO();
        answerDTO.setQuestionCode(questionCode);
        answerDTO.setValue(value);

        return answerDTO;
    }

    private Answer answer(String questionCode, Object value) {
        Answer answer = new Answer();
        answer.setQuestionCode(questionCode);
        answer.setValue(value);

        return answer;
    }

}