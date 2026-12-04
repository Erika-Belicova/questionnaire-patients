package com.questionnairepatients.repository;

import com.questionnairepatients.model.entity.Participation;
import org.jspecify.annotations.NonNull;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * Repository des participations.
 * Permet de récupérer l'historique des participations d'un patient
 * et de vérifier s'il en a encore avant sa suppression.
 */
public interface ParticipationRepository extends MongoRepository<@NonNull Participation, @NonNull String> {

    // renvoie les participations d'un patient, des plus récentes aux plus anciennes
    List<Participation> findByPatientIdOrderBySubmittedAtDesc(String patientId);

    // vérifie si un patient a encore des participations
    boolean existsByPatientId(String patientId);

}