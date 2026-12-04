package com.questionnairepatients.repository;

import com.questionnairepatients.TestcontainersConfiguration;
import com.questionnairepatients.model.entity.Patient;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
@Import(TestcontainersConfiguration.class)
class PatientRepositoryTest {

    private static final String TOULOUSE_ID = "650000000000000000000001";
    private static final String MONTAUBAN_ID = "650000000000000000000002";

    private static final Pageable FIVE_BY_NAME =
            PageRequest.of(0, 5, Sort.by("lastName", "firstName"));

    @Autowired
    private PatientRepository patientRepository;

    @BeforeEach
    void setUp() {
        // mêmes patients que le seed : 12 patients, 2 établissements, 4 services
        savePatient("Camille", "Martin", "Cardiologie", TOULOUSE_ID);
        savePatient("Louis", "Bernard", "Chirurgie", TOULOUSE_ID);
        savePatient("Inès", "Petit", "Maternité", TOULOUSE_ID);
        savePatient("Hugo", "Durand", "Cardiologie", MONTAUBAN_ID);
        savePatient("Sarah", "Moreau", "Pneumologie", MONTAUBAN_ID);
        savePatient("Nathan", "Leroy", "Chirurgie", TOULOUSE_ID);
        savePatient("Emma", "Roux", "Pneumologie", TOULOUSE_ID);
        savePatient("Julien", "Marchand", "Cardiologie", TOULOUSE_ID);
        savePatient("Chloé", "Fournier", "Maternité", MONTAUBAN_ID);
        savePatient("Thomas", "Girard", "Chirurgie", MONTAUBAN_ID);
        savePatient("Manon", "Lambert", "Cardiologie", MONTAUBAN_ID);
        savePatient("Lucas", "Martinez", "Pneumologie", TOULOUSE_ID);
    }

    @AfterEach
    void tearDown() {
        // les tests MongoDB ne sont pas annulés automatiquement, d'où le nettoyage explicite
        patientRepository.deleteAll();
    }

    private void savePatient(String firstName, String lastName, String service, String establishmentId) {
        Patient patient = new Patient();
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setService(service);
        patient.setEstablishmentId(establishmentId);

        patientRepository.save(patient);
    }

    // pagination

    @Test
    void searchShouldReturnFirstPageWithTotalsWhenNoFilterIsGiven() {
        // act
        Page<@NonNull Patient> page = patientRepository.search(null, null, null, FIVE_BY_NAME);

        // assert
        assertThat(page.getContent()).extracting(Patient::getLastName)
                .containsExactly("Bernard", "Durand", "Fournier", "Girard", "Lambert");
        assertThat(page.getTotalElements()).isEqualTo(12);
        assertThat(page.getTotalPages()).isEqualTo(3);
    }

    @Test
    void searchShouldReturnPartialLastPage() {
        // act
        Page<@NonNull Patient> page = patientRepository.search(null, null, null, PageRequest.of(2, 5, FIVE_BY_NAME.getSort()));

        // assert
        assertThat(page.getContent()).extracting(Patient::getLastName)
                .containsExactly("Petit", "Roux");
    }

    @Test
    void searchShouldReturnEmptyPageWhenPageIsBeyondTheLastOne() {
        // act
        Page<@NonNull Patient> page = patientRepository.search(null, null, null, PageRequest.of(3, 5, FIVE_BY_NAME.getSort()));

        // assert : aucun contenu, mais le total reste connu
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(12);
    }

    // filtres

    @Test
    void searchShouldFilterByEstablishment() {
        // act
        Page<@NonNull Patient> page = patientRepository.search(TOULOUSE_ID, null, null, PageRequest.of(0, 20));

        // assert
        assertThat(page.getTotalElements()).isEqualTo(7);
        assertThat(page.getContent()).allMatch(patient -> TOULOUSE_ID.equals(patient.getEstablishmentId()));
    }

    @Test
    void searchShouldFilterByService() {
        // act
        Page<@NonNull Patient> page = patientRepository.search(null, "Cardiologie", null, FIVE_BY_NAME);

        // assert
        assertThat(page.getContent()).extracting(Patient::getLastName)
                .containsExactly("Durand", "Lambert", "Marchand", "Martin");
    }

    @Test
    void searchShouldFilterByNameIgnoringCase() {
        // act
        Page<@NonNull Patient> page = patientRepository.search(null, null, "MAR", FIVE_BY_NAME);

        // assert
        assertThat(page.getContent()).extracting(Patient::getLastName)
                .containsExactly("Marchand", "Martin", "Martinez");
    }

    @Test
    void searchShouldFilterByLastName() {
        // act
        Page<@NonNull Patient> page =
                patientRepository.search(null, null, "Martin", FIVE_BY_NAME);

        // assert
        assertThat(page.getContent()).extracting(Patient::getLastName)
                .containsExactly("Martin", "Martinez");
    }

    @Test
    void searchShouldFilterByFirstName() {
        // act
        Page<@NonNull Patient> page =
                patientRepository.search(null, null, "Camille", FIVE_BY_NAME);

        // assert
        assertThat(page.getContent()).extracting(Patient::getFirstName)
                .containsExactly("Camille");
    }

    @Test
    void searchShouldIgnoreBlankFilters() {
        // arrange
        Pageable pageable = PageRequest.of(0, 20);

        // act
        Page<@NonNull Patient> result = patientRepository.search(
                " ",
                "",
                null,
                pageable
        );

        // assert
        assertThat(result.getContent()).hasSize(12);
        assertThat(result.getTotalElements()).isEqualTo(12);
    }

    @Test
    void searchShouldCombineFilters() {
        // act
        Page<@NonNull Patient> page = patientRepository.search(TOULOUSE_ID, "Cardiologie", "mar", FIVE_BY_NAME);

        // assert : Martinez est exclu à cause du service
        assertThat(page.getContent()).extracting(Patient::getLastName)
                .containsExactly("Marchand", "Martin");
    }

    @Test
    void searchShouldTreatNameAsPlainTextAndNotAsRegularExpression() {
        // act
        Page<@NonNull Patient> page = patientRepository.search(null, null, ".*", FIVE_BY_NAME);

        // assert
        assertThat(page.getContent()).isEmpty();
    }

}