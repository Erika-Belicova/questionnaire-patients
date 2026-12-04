package com.questionnairepatients.repository;

import com.questionnairepatients.model.entity.Patient;
import org.jspecify.annotations.NonNull;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Repository des patients.
 * La recherche filtrée et paginée est fournie par le repository personnalisé.
 */
public interface PatientRepository extends MongoRepository<@NonNull Patient, @NonNull String>, PatientRepositoryCustom {

}