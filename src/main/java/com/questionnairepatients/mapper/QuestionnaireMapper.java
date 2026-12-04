package com.questionnairepatients.mapper;

import com.questionnairepatients.dto.questionnaire.QuestionResponseDTO;
import com.questionnairepatients.dto.questionnaire.QuestionnaireResponseDTO;
import com.questionnairepatients.model.entity.Question;
import com.questionnairepatients.model.entity.Questionnaire;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper chargé de convertir les entités questionnaire en DTO.
 * Gère la conversion des questions imbriquées.
 */
@Component
public class QuestionnaireMapper {

    private final ModelMapper modelMapper;

    public QuestionnaireMapper(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    // convertit une entité Questionnaire en QuestionnaireResponseDTO
    public QuestionnaireResponseDTO toResponseDTO(Questionnaire questionnaire) {
        QuestionnaireResponseDTO responseDTO =
                modelMapper.map(questionnaire, QuestionnaireResponseDTO.class);

        // les questions imbriquées sont converties explicitement en QuestionResponseDTO
        responseDTO.setQuestions(toQuestionResponseDTOs(questionnaire.getQuestions()));

        return responseDTO;
    }

    // convertit une liste d'entités Question en QuestionResponseDTO - une liste null donne une liste vide
    private List<QuestionResponseDTO> toQuestionResponseDTOs(List<Question> questions) {
        if (questions == null) {
            return List.of();
        }

        return questions.stream()
                .map(this::toQuestionResponseDTO)
                .toList();
    }

    // convertit une entité Question en QuestionResponseDTO
    private QuestionResponseDTO toQuestionResponseDTO(Question question) {
        return modelMapper.map(question, QuestionResponseDTO.class);
    }

}