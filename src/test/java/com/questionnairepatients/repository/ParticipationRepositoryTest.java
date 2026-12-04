package com.questionnairepatients.repository;

import com.questionnairepatients.TestcontainersConfiguration;
import com.questionnairepatients.model.entity.Participation;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
@Import(TestcontainersConfiguration.class)
class ParticipationRepositoryTest {

    private static final String PATIENT_ONE_ID = "650000000000000000000001";
    private static final String PATIENT_TWO_ID = "650000000000000000000002";
    private static final String UNKNOWN_PATIENT_ID = "650000000000000000000003";
    private static final String QUESTIONNAIRE_ID = "650000000000000000000010";

    @Autowired
    private ParticipationRepository participationRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void setUp() {
        // participations de deux patients, avec des dates de soumission différentes
        saveParticipation(PATIENT_ONE_ID, "2026-01-10T10:00:00Z");
        saveParticipation(PATIENT_TWO_ID, "2026-01-12T10:00:00Z");
        saveParticipation(PATIENT_ONE_ID, "2026-01-15T10:00:00Z");
    }

    @AfterEach
    void tearDown() {
        // les tests MongoDB ne sont pas annulés automatiquement, d'où le nettoyage explicite
        participationRepository.deleteAll();
    }

    private void saveParticipation(String patientId, String submittedAt) {
        Participation participation = new Participation();
        participation.setPatientId(patientId);
        participation.setQuestionnaireId(QUESTIONNAIRE_ID);

        Participation saved = participationRepository.save(participation);

        // fixe une date connue après l'enregistrement, pour ne pas dépendre de l'horodatage automatique
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(saved.getId())),
                new Update().set("submittedAt", Instant.parse(submittedAt)),
                Participation.class
        );
    }

    // findByPatientIdOrderBySubmittedAtDesc

    @Test
    void findByPatientIdShouldReturnParticipationsInDescendingDateOrder() {

        // act
        List<@NonNull Participation> participations =
                participationRepository.findByPatientIdOrderBySubmittedAtDesc(PATIENT_ONE_ID);

        // assert : seules les participations du patient demandé sont renvoyées, des plus récentes aux plus anciennes
        assertThat(participations).hasSize(2);
        assertThat(participations)
                .extracting(Participation::getSubmittedAt)
                .containsExactly(
                        Instant.parse("2026-01-15T10:00:00Z"),
                        Instant.parse("2026-01-10T10:00:00Z")
                );
        assertThat(participations)
                .allMatch(participation -> PATIENT_ONE_ID.equals(participation.getPatientId()));
    }

    @Test
    void findByPatientIdShouldReturnEmptyListWhenNoParticipationsExist() {

        // act
        List<@NonNull Participation> participations =
                participationRepository.findByPatientIdOrderBySubmittedAtDesc(UNKNOWN_PATIENT_ID);

        // assert
        assertThat(participations).isEmpty();
    }

    // existsByPatientId

    @Test
    void existsByPatientIdShouldReturnTrueWhenParticipationsExist() {

        // act
        boolean exists = participationRepository.existsByPatientId(PATIENT_ONE_ID);

        // assert
        assertThat(exists).isTrue();
    }

    @Test
    void existsByPatientIdShouldReturnFalseWhenNoParticipationsExist() {

        // act
        boolean exists = participationRepository.existsByPatientId(UNKNOWN_PATIENT_ID);

        // assert
        assertThat(exists).isFalse();
    }

}