package com.questionnairepatients.service;

import com.questionnairepatients.dto.questionnaire.QuestionnaireResponseDTO;
import com.questionnairepatients.exception.ResourceNotFoundException;
import com.questionnairepatients.mapper.QuestionnaireMapper;
import com.questionnairepatients.model.entity.Questionnaire;
import com.questionnairepatients.repository.QuestionnaireRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionnaireServiceTest {

    private static final String QUESTIONNAIRE_ID = "660000000000000000000001";

    @Mock
    private QuestionnaireRepository questionnaireRepository;

    @Mock
    private QuestionnaireMapper questionnaireMapper;

    @InjectMocks
    private QuestionnaireService questionnaireService;

    @Test
    void getQuestionnaireByIdShouldReturnQuestionnaireWhenItExists() {
        // arrange
        Questionnaire questionnaire = new Questionnaire();
        questionnaire.setId(QUESTIONNAIRE_ID);
        questionnaire.setTitle("Sortie d'hospitalisation");
        questionnaire.setVersion(1);

        QuestionnaireResponseDTO response = new QuestionnaireResponseDTO();

        when(questionnaireRepository.findById(QUESTIONNAIRE_ID)).thenReturn(Optional.of(questionnaire));
        when(questionnaireMapper.toResponseDTO(questionnaire)).thenReturn(response);

        // act
        QuestionnaireResponseDTO result = questionnaireService.getQuestionnaireById(QUESTIONNAIRE_ID);

        // assert : le service renvoie le DTO produit par le mapper à partir du questionnaire trouvé
        assertThat(result).isSameAs(response);
    }

    @Test
    void getQuestionnaireByIdShouldThrowExceptionWhenItDoesNotExist() {
        // arrange
        when(questionnaireRepository.findById(QUESTIONNAIRE_ID)).thenReturn(Optional.empty());

        // act & assert
        assertThatThrownBy(() -> questionnaireService.getQuestionnaireById(QUESTIONNAIRE_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Questionnaire introuvable avec l'identifiant : " + QUESTIONNAIRE_ID);

        // vérification qu'aucune conversion n'est effectuée
        verifyNoInteractions(questionnaireMapper);
    }

}