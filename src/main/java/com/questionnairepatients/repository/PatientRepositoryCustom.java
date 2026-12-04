package com.questionnairepatients.repository;

import com.questionnairepatients.model.entity.Patient;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Requêtes personnalisées sur les patients, qu'un nom de méthode dérivée ne permet pas d'exprimer.
 */
public interface PatientRepositoryCustom {

    // renvoie une page de patients correspondant à tous les filtres renseignés
    Page<@NonNull Patient> search(String establishmentId, String service, String name, Pageable pageable);

}