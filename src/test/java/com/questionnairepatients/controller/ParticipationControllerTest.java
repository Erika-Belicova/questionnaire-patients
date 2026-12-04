package com.questionnairepatients.controller;

import com.questionnairepatients.TestcontainersConfiguration;
import com.questionnairepatients.model.entity.Answer;
import com.questionnairepatients.model.entity.Establishment;
import com.questionnairepatients.model.entity.Participation;
import com.questionnairepatients.model.entity.Patient;
import com.questionnairepatients.model.entity.Question;
import com.questionnairepatients.model.entity.Questionnaire;
import com.questionnairepatients.model.enums.QuestionType;
import com.questionnairepatients.repository.EstablishmentRepository;
import com.questionnairepatients.repository.ParticipationRepository;
import com.questionnairepatients.repository.PatientRepository;
import com.questionnairepatients.repository.QuestionnaireRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests d'intégration : contrôleur, service, repository et MongoDB réel (Testcontainers), via MockMvc
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ParticipationControllerTest {

    private static final String PARTICIPATIONS_URL = "/participations";
    private static final String UNKNOWN_ID = "665f1a2b3c4d5e6f78901234";
    private static final String COMMENT = "Personnel très accueillant.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private EstablishmentRepository establishmentRepository;

    @Autowired
    private QuestionnaireRepository questionnaireRepository;

    @Autowired
    private ParticipationRepository participationRepository;

    private Patient patient;
    private Questionnaire questionnaire;

    @BeforeEach
    void setUp() {
        // même établissement, patient et questionnaire que le seed
        Establishment establishment = new Establishment();
        establishment.setName("Clinique des Tilleuls");
        establishment.setCity("Toulouse");
        establishment = establishmentRepository.save(establishment);

        patient = new Patient();
        patient.setFirstName("Camille");
        patient.setLastName("Martin");
        patient.setService("Cardiologie");
        patient.setEstablishmentId(establishment.getId());
        patient = patientRepository.save(patient);

        questionnaire = questionnaireRepository.save(createQuestionnaire());
    }

    @AfterEach
    void tearDown() {
        // les tests MongoDB ne sont pas annulés automatiquement, d'où le nettoyage explicite
        participationRepository.deleteAll();
        patientRepository.deleteAll();
        questionnaireRepository.deleteAll();
        establishmentRepository.deleteAll();
    }

    // création

    // une participation valide est créée et enregistrée en base
    @Test
    void shouldCreateParticipationWithValidAnswers() throws Exception {
        // act & assert : réponse HTTP
        mockMvc.perform(post(PARTICIPATIONS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validParticipationRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.patientId").value(patient.getId()))
                .andExpect(jsonPath("$.questionnaireId").value(questionnaire.getId()))
                .andExpect(jsonPath("$.submittedAt").isNotEmpty())
                .andExpect(jsonPath("$.answers", hasSize(3)));

        // assert : la participation est bien enregistrée en base
        List<Participation> savedParticipations = participationRepository.findAll();
        assertThat(savedParticipations).hasSize(1);

        Participation saved = savedParticipations.getFirst();
        assertThat(saved.getPatientId()).isEqualTo(patient.getId());
        assertThat(saved.getQuestionnaireId()).isEqualTo(questionnaire.getId());
        assertThat(saved.getAnswers())
                .extracting(Answer::getQuestionCode, Answer::getValue)
                .containsExactly(tuple("Q1", 4), tuple("Q2", "Oui"), tuple("Q3", COMMENT));
    }

    // une réponse hors règles est refusée (400) et rien n'est enregistré
    @Test
    void shouldRejectParticipationWithInvalidAnswers() throws Exception {
        // arrange : Q1 hors limites
        String request = """
                {
                    "patientId": "%s",
                    "questionnaireId": "%s",
                    "answers": [
                        {"questionCode": "Q1", "value": 6},
                        {"questionCode": "Q2", "value": "Oui"}
                    ]
                }
                """.formatted(patient.getId(), questionnaire.getId());

        // act & assert : le message du validateur est renvoyé au client
        mockMvc.perform(post(PARTICIPATIONS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.Q1").value("doit être un nombre entier entre 1 et 5"));

        assertThat(participationRepository.findAll()).isEmpty();
    }

    // une requête sans liste de réponses est refusée (400)
    @Test
    void shouldRejectParticipationWhenAnswersAreMissing() throws Exception {
        // arrange
        String request = """
                {
                    "patientId": "%s",
                    "questionnaireId": "%s"
                }
                """.formatted(patient.getId(), questionnaire.getId());

        // act & assert
        mockMvc.perform(post(PARTICIPATIONS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.answers").value("Les réponses sont obligatoires"));

        assertThat(participationRepository.findAll()).isEmpty();
    }

    // un patient inconnu renvoie une erreur 404
    @Test
    void shouldReturnNotFoundWhenPatientDoesNotExist() throws Exception {
        // arrange
        String request = validParticipationRequest().replace(patient.getId(), UNKNOWN_ID);

        // act & assert
        mockMvc.perform(post(PARTICIPATIONS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Patient introuvable avec l'identifiant : " + UNKNOWN_ID));
    }

    // un questionnaire inconnu renvoie une erreur 404
    @Test
    void shouldReturnNotFoundWhenQuestionnaireDoesNotExist() throws Exception {
        // arrange
        String request = validParticipationRequest().replace(questionnaire.getId(), UNKNOWN_ID);

        // act & assert
        mockMvc.perform(post(PARTICIPATIONS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isNotFound());
    }

    // consultation

    // une participation existante est renvoyée
    @Test
    void shouldRetrieveExistingParticipation() throws Exception {
        // arrange
        Participation participation = createParticipation();

        // act & assert
        mockMvc.perform(get(PARTICIPATIONS_URL + "/" + participation.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(participation.getId()))
                .andExpect(jsonPath("$.patientId").value(patient.getId()))
                .andExpect(jsonPath("$.answers", hasSize(3)));
    }

    // une participation inconnue renvoie une erreur 404
    @Test
    void shouldReturnNotFoundWhenParticipationDoesNotExist() throws Exception {
        // act & assert
        mockMvc.perform(get(PARTICIPATIONS_URL + "/" + UNKNOWN_ID))
                .andExpect(status().isNotFound());
    }

    // modification partielle

    // seules les réponses envoyées sont modifiées, les autres sont conservées
    @Test
    void shouldUpdateOnlySubmittedAnswers() throws Exception {
        // arrange : seule Q1 est envoyée
        Participation participation = createParticipation();

        String updateRequest = """
                {
                    "answers": [
                        {"questionCode": "Q1", "value": 5}
                    ]
                }
                """;

        // act & assert : Q1 est modifiée, Q2 et Q3 sont conservées
        mockMvc.perform(patch(PARTICIPATIONS_URL + "/" + participation.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answers", hasSize(3)))
                .andExpect(jsonPath("$.answers[0].value").value(5));

        Participation updated = participationRepository.findById(participation.getId()).orElseThrow();
        assertThat(updated.getAnswers())
                .extracting(Answer::getQuestionCode, Answer::getValue)
                .containsExactly(tuple("Q1", 5), tuple("Q2", "Oui"), tuple("Q3", COMMENT));
    }

    // la suppression d'une réponse obligatoire est refusée (400) et rien n'est modifié
    @Test
    void shouldRejectUpdateRemovingRequiredAnswer() throws Exception {
        // arrange : une valeur null sur Q2 tente de supprimer une réponse obligatoire
        Participation participation = createParticipation();

        String updateRequest = """
                {
                    "answers": [
                        {"questionCode": "Q2", "value": null}
                    ]
                }
                """;

        // act & assert
        mockMvc.perform(patch(PARTICIPATIONS_URL + "/" + participation.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.Q2").value("est obligatoire"));

        // la participation enregistrée n'a pas changé
        Participation unchanged = participationRepository.findById(participation.getId()).orElseThrow();
        assertThat(unchanged.getAnswers()).extracting(Answer::getQuestionCode).containsExactly("Q1", "Q2", "Q3");
    }

    // la modification d'une participation inconnue renvoie une erreur 404
    @Test
    void shouldReturnNotFoundWhenUpdatingUnknownParticipation() throws Exception {
        // arrange
        String updateRequest = """
                {
                    "answers": [
                        {"questionCode": "Q1", "value": 5}
                    ]
                }
                """;

        // act & assert
        mockMvc.perform(patch(PARTICIPATIONS_URL + "/" + UNKNOWN_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isNotFound());
    }

    // suppression

    // une participation existante est supprimée de la base
    @Test
    void shouldDeleteExistingParticipation() throws Exception {
        // arrange
        Participation participation = createParticipation();

        // act & assert
        mockMvc.perform(delete(PARTICIPATIONS_URL + "/" + participation.getId()))
                .andExpect(status().isNoContent());

        assertThat(participationRepository.existsById(participation.getId())).isFalse();
    }

    // la suppression d'une participation inconnue renvoie une erreur 404
    @Test
    void shouldReturnNotFoundWhenDeletingUnknownParticipation() throws Exception {
        // act & assert
        mockMvc.perform(delete(PARTICIPATIONS_URL + "/" + UNKNOWN_ID))
                .andExpect(status().isNotFound());
    }

    // réponses d'un patient

    // les participations d'un patient sont renvoyées
    @Test
    void shouldReturnPatientAnswers() throws Exception {
        // arrange
        createParticipation();

        // act & assert
        mockMvc.perform(get("/patients/" + patient.getId() + "/reponses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].patientId").value(patient.getId()))
                .andExpect(jsonPath("$[0].answers", hasSize(3)));
    }

    // les réponses d'un patient inconnu renvoient une erreur 404
    @Test
    void shouldReturnNotFoundWhenRetrievingAnswersForUnknownPatient() throws Exception {
        // act & assert
        mockMvc.perform(get("/patients/" + UNKNOWN_ID + "/reponses"))
                .andExpect(status().isNotFound());
    }

    // utilitaires

    // mêmes questions et règles que le seed
    private Questionnaire createQuestionnaire() {
        Question rating = new Question();
        rating.setCode("Q1");
        rating.setLabel("Comment évaluez-vous la qualité de l’accueil dans le service ?");
        rating.setType(QuestionType.INTEGER);
        rating.setRequired(true);
        rating.setMin(1);
        rating.setMax(5);

        Question information = new Question();
        information.setCode("Q2");
        information.setLabel("Avez-vous reçu des informations claires sur votre traitement de sortie ?");
        information.setType(QuestionType.SINGLE_CHOICE);
        information.setRequired(true);
        information.setOptions(List.of("Oui", "Non", "Partiellement"));

        Question comment = new Question();
        comment.setCode("Q3");
        comment.setLabel("Avez-vous des remarques ou des suggestions ?");
        comment.setType(QuestionType.TEXT);
        comment.setRequired(false);
        comment.setMaxLength(500);

        Questionnaire result = new Questionnaire();
        result.setTitle("Sortie d'hospitalisation");
        result.setVersion(1);
        result.setQuestions(List.of(rating, information, comment));

        return result;
    }

    // participation enregistrée avec les trois réponses
    private Participation createParticipation() {
        Participation participation = new Participation();
        participation.setPatientId(patient.getId());
        participation.setQuestionnaireId(questionnaire.getId());
        participation.setAnswers(List.of(answer("Q1", 4), answer("Q2", "Oui"), answer("Q3", COMMENT)));

        return participationRepository.save(participation);
    }

    // requête de création valide avec les trois réponses
    private String validParticipationRequest() {
        return """
                {
                    "patientId": "%s",
                    "questionnaireId": "%s",
                    "answers": [
                        {"questionCode": "Q1", "value": 4},
                        {"questionCode": "Q2", "value": "Oui"},
                        {"questionCode": "Q3", "value": "%s"}
                    ]
                }
                """.formatted(patient.getId(), questionnaire.getId(), COMMENT);
    }

    private Answer answer(String questionCode, Object value) {
        Answer answer = new Answer();
        answer.setQuestionCode(questionCode);
        answer.setValue(value);

        return answer;
    }

}