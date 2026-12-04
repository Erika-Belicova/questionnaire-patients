package com.questionnairepatients.service;

import com.questionnairepatients.dto.questionnaire.QuestionnaireResponseDTO;
import com.questionnairepatients.exception.ResourceNotFoundException;
import com.questionnairepatients.mapper.QuestionnaireMapper;
import com.questionnairepatients.model.entity.Questionnaire;
import com.questionnairepatients.repository.QuestionnaireRepository;
import org.springframework.stereotype.Service;

/**
 * Service de consultation des questionnaires et de leurs questions imbriquées.
 */
@Service
public class QuestionnaireService {

    private final QuestionnaireRepository questionnaireRepository;
    private final QuestionnaireMapper questionnaireMapper;

    public QuestionnaireService(
            QuestionnaireRepository questionnaireRepository,
            QuestionnaireMapper questionnaireMapper) {
        this.questionnaireRepository = questionnaireRepository;
        this.questionnaireMapper = questionnaireMapper;
    }

    // renvoie un questionnaire à partir de son identifiant, ou lève une exception s'il n'existe pas
    public QuestionnaireResponseDTO getQuestionnaireById(String id) {
        Questionnaire questionnaire = questionnaireRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Questionnaire introuvable avec l'identifiant : " + id
                ));

        return questionnaireMapper.toResponseDTO(questionnaire);
    }

}