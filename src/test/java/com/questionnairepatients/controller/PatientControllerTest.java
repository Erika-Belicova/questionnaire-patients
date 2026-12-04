package com.questionnairepatients.controller;

import com.questionnairepatients.TestcontainersConfiguration;
import com.questionnairepatients.model.entity.Establishment;
import com.questionnairepatients.model.entity.Participation;
import com.questionnairepatients.model.entity.Patient;
import com.questionnairepatients.repository.EstablishmentRepository;
import com.questionnairepatients.repository.ParticipationRepository;
import com.questionnairepatients.repository.PatientRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests d'intégration : contrôleur, service, repository et MongoDB réel (Testcontainers), via MockMvc
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PatientControllerTest {

    private static final String PATIENTS_URL = "/patients";
    private static final String UNKNOWN_ID = "665f1a2b3c4d5e6f78901234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private EstablishmentRepository establishmentRepository;

    @Autowired
    private ParticipationRepository participationRepository;

    private Establishment toulouse;
    private Establishment montauban;

    @BeforeEach
    void setUp() {
        // mêmes établissements que le seed
        toulouse = createEstablishment("Clinique des Tilleuls", "Toulouse");
        montauban = createEstablishment("Hôpital des Deux Rives", "Montauban");
    }

    @AfterEach
    void tearDown() {
        // les documents dépendants sont supprimés avant les documents qu'ils référencent
        participationRepository.deleteAll();
        patientRepository.deleteAll();
        establishmentRepository.deleteAll();
    }

    // création

    // un patient valide est créé avec ses dates de création et de modification
    @Test
    void createPatientShouldReturnCreatedWhenRequestIsValid() throws Exception {
        // act & assert
        mockMvc.perform(post(PATIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(patientRequest("Jean", "Dupont", "Cardiologie", toulouse.getId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.firstName").value("Jean"))
                .andExpect(jsonPath("$.lastName").value("Dupont"))
                .andExpect(jsonPath("$.service").value("Cardiologie"))
                .andExpect(jsonPath("$.establishmentId").value(toulouse.getId()))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());

        assertThat(patientRepository.findAll())
                .extracting(Patient::getLastName)
                .containsExactly("Dupont");
    }

    // une requête vide est refusée (400) avec une erreur par champ obligatoire
    @Test
    void createPatientShouldReturnBadRequestWhenRequiredFieldsAreMissing() throws Exception {
        // act & assert
        mockMvc.perform(post(PATIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.firstName").value("Le prénom est obligatoire"))
                .andExpect(jsonPath("$.validationErrors.lastName").value("Le nom est obligatoire"))
                .andExpect(jsonPath("$.validationErrors.service").value("Le service est obligatoire"))
                .andExpect(jsonPath("$.validationErrors.establishmentId").exists());

        assertThat(patientRepository.findAll()).isEmpty();
    }

    // un identifiant d'établissement au mauvais format est refusé (400) avant tout accès à la base
    @Test
    void createPatientShouldReturnBadRequestWhenEstablishmentIdIsInvalid() throws Exception {
        // act & assert
        mockMvc.perform(post(PATIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(patientRequest("Jean", "Dupont", "Cardiologie", "abc"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.establishmentId")
                        .value("L'identifiant de l'établissement doit être un ObjectId MongoDB valide"));
    }

    // un établissement inconnu renvoie une erreur 404
    @Test
    void createPatientShouldReturnNotFoundWhenEstablishmentDoesNotExist() throws Exception {
        // act & assert
        mockMvc.perform(post(PATIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(patientRequest("Jean", "Dupont", "Cardiologie", UNKNOWN_ID))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Établissement introuvable avec l'identifiant : " + UNKNOWN_ID));
    }

    // liste

    // sans tri demandé, les patients sont renvoyés triés par nom puis prénom
    @Test
    void getPatientsShouldReturnPatientsSortedByNameByDefault() throws Exception {
        // arrange : patients créés dans le désordre
        createPatient("Louis", "Bernard", "Chirurgie", toulouse);
        createPatient("Camille", "Martin", "Cardiologie", toulouse);
        createPatient("Hugo", "Durand", "Cardiologie", montauban);

        // act & assert
        mockMvc.perform(get(PATIENTS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[*].lastName", contains("Bernard", "Durand", "Martin")));
    }

    // les filtres établissement, service et nom se cumulent
    @Test
    void getPatientsShouldApplyFilters() throws Exception {
        // arrange
        createPatient("Camille", "Martin", "Cardiologie", toulouse);
        createPatient("Lucas", "Martinez", "Pneumologie", toulouse);
        createPatient("Manon", "Martin", "Cardiologie", montauban);

        // act & assert : seule Camille Martin correspond aux trois filtres
        mockMvc.perform(get(PATIENTS_URL)
                        .param("establishmentId", toulouse.getId())
                        .param("service", "Cardiologie")
                        .param("name", "martin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].firstName").value("Camille"))
                .andExpect(jsonPath("$.content[0].lastName").value("Martin"));
    }

    // la pagination limite le nombre de résultats et renvoie les totaux
    @Test
    void getPatientsShouldApplyPagination() throws Exception {
        // arrange
        createPatient("Louis", "Bernard", "Chirurgie", toulouse);
        createPatient("Hugo", "Durand", "Cardiologie", montauban);
        createPatient("Camille", "Martin", "Cardiologie", toulouse);

        // act & assert : première page de deux patients
        mockMvc.perform(get(PATIENTS_URL)
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    // un identifiant d'établissement mal formé renvoie une page vide, et non une erreur
    @Test
    void getPatientsShouldReturnEmptyPageWhenEstablishmentIdIsInvalid() throws Exception {
        // arrange
        createPatient("Camille", "Martin", "Cardiologie", toulouse);

        // act & assert
        mockMvc.perform(get(PATIENTS_URL).param("establishmentId", "abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    // consultation

    // un patient existant est renvoyé
    @Test
    void getPatientByIdShouldReturnPatientWhenPatientExists() throws Exception {
        // arrange
        Patient patient = createPatient("Camille", "Martin", "Cardiologie", toulouse);

        // act & assert
        mockMvc.perform(get(PATIENTS_URL + "/" + patient.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(patient.getId()))
                .andExpect(jsonPath("$.firstName").value("Camille"))
                .andExpect(jsonPath("$.lastName").value("Martin"));
    }

    // un patient inconnu renvoie une erreur 404
    @Test
    void getPatientByIdShouldReturnNotFoundWhenPatientDoesNotExist() throws Exception {
        // act & assert
        mockMvc.perform(get(PATIENTS_URL + "/" + UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Patient introuvable avec l'identifiant : " + UNKNOWN_ID));
    }

    // modification

    // un patient existant est modifié en base, y compris son établissement
    @Test
    void updatePatientShouldReturnUpdatedPatientWhenRequestIsValid() throws Exception {
        // arrange : le patient change de service et d'établissement
        Patient patient = createPatient("Camille", "Martin", "Cardiologie", toulouse);

        // act & assert
        mockMvc.perform(put(PATIENTS_URL + "/" + patient.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(patientRequest("Camille", "Martin", "Chirurgie", montauban.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(patient.getId()))
                .andExpect(jsonPath("$.service").value("Chirurgie"))
                .andExpect(jsonPath("$.establishmentId").value(montauban.getId()));

        Patient updated = patientRepository.findById(patient.getId()).orElseThrow();
        assertThat(updated.getService()).isEqualTo("Chirurgie");
        assertThat(updated.getEstablishmentId()).isEqualTo(montauban.getId());
        assertThat(updated.getUpdatedAt()).isNotNull();
    }

    // une requête de modification vide est refusée (400)
    @Test
    void updatePatientShouldReturnBadRequestWhenRequestIsInvalid() throws Exception {
        // arrange
        Patient patient = createPatient("Camille", "Martin", "Cardiologie", toulouse);

        // act & assert
        mockMvc.perform(put(PATIENTS_URL + "/" + patient.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").exists());
    }

    // la modification d'un patient inconnu renvoie une erreur 404
    @Test
    void updatePatientShouldReturnNotFoundWhenPatientDoesNotExist() throws Exception {
        // act & assert
        mockMvc.perform(put(PATIENTS_URL + "/" + UNKNOWN_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(patientRequest("Camille", "Martin", "Cardiologie", toulouse.getId()))))
                .andExpect(status().isNotFound());
    }

    // suppression

    // un patient sans participation est supprimé de la base
    @Test
    void deletePatientShouldReturnNoContentWhenPatientHasNoParticipations() throws Exception {
        // arrange
        Patient patient = createPatient("Sarah", "Moreau", "Pneumologie", montauban);

        // act & assert
        mockMvc.perform(delete(PATIENTS_URL + "/" + patient.getId()))
                .andExpect(status().isNoContent());

        assertThat(patientRepository.existsById(patient.getId())).isFalse();
    }

    // un patient ayant des participations ne peut pas être supprimé (409)
    @Test
    void deletePatientShouldReturnConflictWhenPatientHasParticipations() throws Exception {
        // arrange
        Patient patient = createPatient("Camille", "Martin", "Cardiologie", toulouse);

        Participation participation = new Participation();
        participation.setPatientId(patient.getId());
        participation.setQuestionnaireId("660000000000000000000001");
        participationRepository.save(participation);

        // act & assert
        mockMvc.perform(delete(PATIENTS_URL + "/" + patient.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Impossible de supprimer le patient " + patient.getId() + " : il a des participations enregistrées"));

        assertThat(patientRepository.existsById(patient.getId())).isTrue();
    }

    // la suppression d'un patient inconnu renvoie une erreur 404
    @Test
    void deletePatientShouldReturnNotFoundWhenPatientDoesNotExist() throws Exception {
        // act & assert
        mockMvc.perform(delete(PATIENTS_URL + "/" + UNKNOWN_ID))
                .andExpect(status().isNotFound());
    }

    // utilitaires

    private Establishment createEstablishment(String name, String city) {
        Establishment establishment = new Establishment();
        establishment.setName(name);
        establishment.setCity(city);

        return establishmentRepository.save(establishment);
    }

    private Patient createPatient(String firstName, String lastName, String service, Establishment establishment) {
        Patient patient = new Patient();
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setService(service);
        patient.setEstablishmentId(establishment.getId());

        return patientRepository.save(patient);
    }

    // corps de requête de création ou de modification d'un patient
    private Map<String, Object> patientRequest(String firstName, String lastName, String service, String establishmentId) {
        return Map.of(
                "firstName", firstName,
                "lastName", lastName,
                "service", service,
                "establishmentId", establishmentId
        );
    }

    private String json(Object body) {
        return objectMapper.writeValueAsString(body);
    }

}