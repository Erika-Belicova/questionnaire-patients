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
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Service de gestion des participations des patients : création, consultation,
 * modification partielle et suppression, ainsi que l'historique des réponses d'un patient.
 */
@Service
public class ParticipationService {

    private final ParticipationRepository participationRepository;
    private final PatientRepository patientRepository;
    private final QuestionnaireRepository questionnaireRepository;
    private final ParticipationMapper participationMapper;
    private final AnswerValidator answerValidator;

    public ParticipationService(
            ParticipationRepository participationRepository,
            PatientRepository patientRepository,
            QuestionnaireRepository questionnaireRepository,
            ParticipationMapper participationMapper,
            AnswerValidator answerValidator) {
        this.participationRepository = participationRepository;
        this.patientRepository = patientRepository;
        this.questionnaireRepository = questionnaireRepository;
        this.participationMapper = participationMapper;
        this.answerValidator = answerValidator;
    }

    // crée une participation après avoir vérifié le patient, le questionnaire et les réponses
    public ParticipationResponseDTO createParticipation(ParticipationRequestDTO requestDTO) {
        checkPatientExists(requestDTO.getPatientId());
        Questionnaire questionnaire = findQuestionnaireById(requestDTO.getQuestionnaireId());

        // les réponses sont validées avant l'enregistrement
        Participation participation = participationMapper.toEntity(requestDTO);
        answerValidator.validate(questionnaire, participation.getAnswers());

        Participation savedParticipation = participationRepository.save(participation);
        return participationMapper.toResponseDTO(savedParticipation);
    }

    // renvoie une participation à partir de son identifiant
    public ParticipationResponseDTO getParticipationById(String id) {
        return participationMapper.toResponseDTO(findParticipationById(id));
    }

    // modifie une ou plusieurs réponses d'une participation (mise à jour partielle)
    public ParticipationResponseDTO updateParticipation(String id, ParticipationUpdateRequestDTO requestDTO) {
        Participation participation = findParticipationById(id);
        Questionnaire questionnaire = findQuestionnaireById(participation.getQuestionnaireId());

        // le résultat complet est validé avec les mêmes règles qu'à la création
        List<Answer> mergedAnswers = mergeAnswers(participation.getAnswers(), requestDTO.getAnswers());
        answerValidator.validate(questionnaire, mergedAnswers);

        participation.setAnswers(mergedAnswers);
        Participation updatedParticipation = participationRepository.save(participation);
        return participationMapper.toResponseDTO(updatedParticipation);
    }

    // supprime une participation
    public void deleteParticipation(String id) {
        participationRepository.delete(findParticipationById(id));
    }

    // renvoie les participations d'un patient, des plus récentes aux plus anciennes
    public List<ParticipationResponseDTO> getPatientAnswers(String patientId) {
        checkPatientExists(patientId);

        return participationRepository.findByPatientIdOrderBySubmittedAtDesc(patientId)
                .stream()
                .map(participationMapper::toResponseDTO)
                .toList();
    }

    // fusionne les réponses envoyées avec les existantes : null supprime une réponse facultative
    private List<Answer> mergeAnswers(List<Answer> existingAnswers, List<AnswerRequestDTO> submittedAnswers) {
        // une même question ne peut être modifiée qu'une fois par requête
        Set<String> submittedCodes = new HashSet<>();
        for (AnswerRequestDTO answerDTO : submittedAnswers) {
            if (!submittedCodes.add(answerDTO.getQuestionCode())) {
                throw new InvalidAnswersException(Map.of(answerDTO.getQuestionCode(), "a reçu plusieurs réponses"));
            }
        }

        Map<String, Answer> answersByCode = new LinkedHashMap<>();
        existingAnswers.forEach(answer -> answersByCode.put(answer.getQuestionCode(), answer));

        for (AnswerRequestDTO answerDTO : submittedAnswers) {
            if (answerDTO.getValue() == null) {
                answersByCode.remove(answerDTO.getQuestionCode());
            } else {
                answersByCode.put(answerDTO.getQuestionCode(), participationMapper.toAnswerEntity(answerDTO));
            }
        }

        return new ArrayList<>(answersByCode.values());
    }

    // renvoie une participation ou lève une exception si elle n'existe pas
    private Participation findParticipationById(String id) {
        return participationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Participation introuvable avec l'identifiant : " + id
                ));
    }

    // renvoie un questionnaire ou lève une exception s'il n'existe pas
    private Questionnaire findQuestionnaireById(String id) {
        return questionnaireRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Questionnaire introuvable avec l'identifiant : " + id
                ));
    }

    // lève une exception si le patient n'existe pas
    private void checkPatientExists(String patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient introuvable avec l'identifiant : " + patientId);
        }
    }

}