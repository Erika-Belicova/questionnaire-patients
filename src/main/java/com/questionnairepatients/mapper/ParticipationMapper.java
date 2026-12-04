package com.questionnairepatients.mapper;

import com.questionnairepatients.dto.participation.AnswerRequestDTO;
import com.questionnairepatients.dto.participation.AnswerResponseDTO;
import com.questionnairepatients.dto.participation.ParticipationRequestDTO;
import com.questionnairepatients.dto.participation.ParticipationResponseDTO;
import com.questionnairepatients.model.entity.Answer;
import com.questionnairepatients.model.entity.Participation;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper chargé des conversions entre les entités participation et leurs DTO.
 * Gère la conversion des réponses imbriquées.
 */
@Component
public class ParticipationMapper {

    private final ModelMapper modelMapper;

    public ParticipationMapper(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
        configureMappings();
    }

    // empêche ModelMapper de convertir automatiquement les listes de réponses imbriquées
    private void configureMappings() {
        modelMapper.typeMap(Participation.class, ParticipationResponseDTO.class)
                .addMappings(mapper -> mapper.skip(ParticipationResponseDTO::setAnswers));

        modelMapper.typeMap(ParticipationRequestDTO.class, Participation.class)
                .addMappings(mapper -> mapper.skip(Participation::setAnswers));
    }

    // convertit une entité Participation en ParticipationResponseDTO
    public ParticipationResponseDTO toResponseDTO(Participation participation) {
        ParticipationResponseDTO responseDTO =
                modelMapper.map(participation, ParticipationResponseDTO.class);

        // les réponses imbriquées sont converties explicitement en AnswerResponseDTO
        responseDTO.setAnswers(toAnswerResponseDTOs(participation.getAnswers()));

        return responseDTO;
    }

    // convertit un ParticipationRequestDTO en entité Participation
    public Participation toEntity(ParticipationRequestDTO requestDTO) {
        Participation participation = modelMapper.map(requestDTO, Participation.class);

        participation.setAnswers(toAnswerEntities(requestDTO.getAnswers()));

        return participation;
    }

    // convertit un AnswerRequestDTO en entité Answer
    public Answer toAnswerEntity(AnswerRequestDTO requestDTO) {
        Answer answer = new Answer();
        answer.setQuestionCode(requestDTO.getQuestionCode());
        answer.setValue(requestDTO.getValue());

        return answer;
    }

    // convertit une liste d'AnswerRequestDTO en entités Answer
    private List<Answer> toAnswerEntities(List<AnswerRequestDTO> answers) {
        return answers.stream()
                .map(this::toAnswerEntity)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    // convertit une liste d'entités Answer en AnswerResponseDTO - une liste null donne une liste vide
    private List<AnswerResponseDTO> toAnswerResponseDTOs(List<Answer> answers) {
        if (answers == null) {
            return List.of();
        }

        return answers.stream()
                .map(this::toAnswerResponseDTO)
                .toList();
    }

    // convertit une entité Answer en AnswerResponseDTO
    private AnswerResponseDTO toAnswerResponseDTO(Answer answer) {
        AnswerResponseDTO responseDTO = new AnswerResponseDTO();
        responseDTO.setQuestionCode(answer.getQuestionCode());
        responseDTO.setValue(answer.getValue());

        return responseDTO;
    }

}