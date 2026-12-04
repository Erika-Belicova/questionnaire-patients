package com.questionnairepatients.repository;

import com.questionnairepatients.model.entity.Establishment;
import org.jspecify.annotations.NonNull;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Repository des établissements.
 * Utilisé pour vérifier l'existence de l'établissement d'un patient.
 */
public interface EstablishmentRepository extends MongoRepository<@NonNull Establishment, @NonNull String> {

}