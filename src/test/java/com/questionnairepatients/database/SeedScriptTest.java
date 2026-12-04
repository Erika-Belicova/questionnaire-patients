package com.questionnairepatients.database;

import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import java.util.*;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Exécute database/seed.js dans une base MongoDB jetable et vérifie le résultat.
// Test JUnit simple, sans contexte Spring (le seed est un script MongoDB indépendant de l'application).
// Un conteneur dédié isole ses données des autres tests.
class SeedScriptTest {

    private static final String DATABASE_NAME = "questionnaire";

    private static MongoDBContainer mongo;
    private static MongoClient client;
    private static MongoDatabase db;

    @BeforeAll
    static void runSeed() throws Exception {
        // arrange : démarrage de MongoDB avec le script de seed copié dans le conteneur
        mongo = new MongoDBContainer(DockerImageName.parse("mongo:8"))
                .withCopyFileToContainer(
                        MountableFile.forHostPath("database/seed.js"), "/seed.js");
        mongo.start();

        // act : exécution du seed sur la base questionnaire
        ExecResult result = mongo.execInContainer(
                "mongosh", "--quiet", DATABASE_NAME, "--file", "/seed.js");

        // assert : le script s'est terminé sans erreur
        assertThat(result.getExitCode())
                .withFailMessage("Échec du seed : %s", result.getStderr() + result.getStdout())
                .isZero();

        client = MongoClients.create(mongo.getReplicaSetUrl(DATABASE_NAME));
        db = client.getDatabase(DATABASE_NAME);
    }

    @AfterAll
    static void tearDown() {
        if (client != null) {
            client.close();
        }
        if (mongo != null) {
            mongo.stop();
        }
    }

    // nombre de documents

    @Test
    void seedShouldCreateExpectedDocumentCounts() {
        // act & assert : l'énoncé demande le questionnaire, 2 établissements,
        // des patients et des participations
        assertThat(db.getCollection("establishments").countDocuments()).isEqualTo(2);
        assertThat(db.getCollection("questionnaires").countDocuments()).isEqualTo(1);
        assertThat(db.getCollection("patients").countDocuments()).isEqualTo(12);
        assertThat(db.getCollection("participations").countDocuments()).isEqualTo(11);
    }

    // références

    @Test
    void seedShouldLinkEveryPatientToAnExistingEstablishment() {
        // arrange
        Set<Object> establishmentIds = idsOf("establishments");

        // act & assert
        for (Document patient : db.getCollection("patients").find()) {
            assertThat(establishmentIds)
                    .as("établissement du patient %s", patient.getString("lastName"))
                    .contains(patient.get("establishmentId"));
        }
    }

    @Test
    void seedShouldCreateExpectedEstablishments() {
        // act
        List<Document> establishments = db.getCollection("establishments")
                .find()
                .into(new ArrayList<>());

        // assert
        assertThat(establishments)
                .extracting(document -> document.getString("name"))
                .containsExactlyInAnyOrder(
                        "Clinique des Tilleuls",
                        "Hôpital des Deux Rives"
                );

        assertThat(establishments)
                .extracting(document -> document.getString("city"))
                .containsExactlyInAnyOrder("Toulouse", "Montauban");
    }

    @Test
    void seedShouldLinkEveryParticipationToAnExistingPatientAndQuestionnaire() {
        // arrange
        Set<Object> patientIds = idsOf("patients");
        Set<Object> questionnaireIds = idsOf("questionnaires");

        // act & assert
        for (Document participation : db.getCollection("participations").find()) {
            assertThat(patientIds).contains(participation.get("patientId"));
            assertThat(questionnaireIds).contains(participation.get("questionnaireId"));
        }
    }

    @Test
    void seedShouldLeaveTwoPatientsWithoutParticipations() {
        // arrange
        Set<Object> patientsWithParticipations = new HashSet<>();
        db.getCollection("participations").find()
                .forEach(participation -> patientsWithParticipations.add(participation.get("patientId")));

        // act
        Set<Object> patientsWithout = idsOf("patients");
        patientsWithout.removeAll(patientsWithParticipations);

        // assert : utile pour tester un historique vide et une suppression réussie
        assertThat(patientsWithout).hasSize(2);
    }

    // les réponses respectent les règles du questionnaire

    @Test
    void seedShouldStoreOnlyValidAnswers() {
        // act & assert
        for (Document participation : db.getCollection("participations").find()) {
            List<Document> answers = participation.getList("answers", Document.class);

            // la conversion en map échoue aussi si un code de question apparaît deux fois
            Map<String, Object> valueByCode = answers.stream().collect(
                    Collectors.toMap(a -> a.getString("questionCode"), a -> a.get("value")));

            assertThat(valueByCode.keySet()).contains("Q1", "Q2").isSubsetOf("Q1", "Q2", "Q3");

            assertThat(valueByCode.get("Q1")).isInstanceOf(Integer.class);
            assertThat((Integer) valueByCode.get("Q1")).isBetween(1, 5);

            assertThat(valueByCode.get("Q2")).isIn("Oui", "Non", "Partiellement");

            // Q3 est facultative : si présente, texte non vide de 500 caractères maximum
            if (valueByCode.containsKey("Q3")) {
                assertThat((String) valueByCode.get("Q3")).isNotBlank().hasSizeLessThanOrEqualTo(500);
            }
        }
    }

    // index

    @Test
    void seedShouldCreateExpectedIndexes() {
        // act & assert
        assertThat(indexNames("establishments")).contains("name_1");
        assertThat(indexNames("patients"))
                .contains("establishmentId_1", "service_1", "lastName_1_firstName_1");
        assertThat(indexNames("participations")).contains("patientId_1_submittedAt_-1");
    }

    @Test
    void seedShouldRejectDuplicateEstablishmentName() {
        // arrange : un établissement qui reprend un nom existant
        MongoCollection<Document> establishments = db.getCollection("establishments");
        Document duplicate = new Document("name", "Clinique des Tilleuls").append("city", "Autre ville");

        // act & assert : l'index unique le refuse
        assertThatThrownBy(() -> establishments.insertOne(duplicate))
                .isInstanceOf(MongoWriteException.class);
    }

    // utilitaires

    private static Set<Object> idsOf(String collection) {
        return db.getCollection(collection).find()
                .map(document -> document.get("_id"))
                .into(new HashSet<>());
    }

    private static List<String> indexNames(String collection) {
        return db.getCollection(collection).listIndexes()
                .map(index -> index.getString("name"))
                .into(new ArrayList<>());
    }

}