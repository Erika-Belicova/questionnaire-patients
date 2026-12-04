package com.questionnairepatients.repository;

import com.questionnairepatients.model.entity.Questionnaire;
import org.jspecify.annotations.NonNull;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Repository des questionnaires et de leurs questions imbriquées.
 */
public interface QuestionnaireRepository extends MongoRepository<@NonNull Questionnaire, @NonNull String> {

}