package com.questionnairepatients.service;

import com.questionnairepatients.dto.patient.PatientRequestDTO;
import com.questionnairepatients.dto.patient.PatientResponseDTO;
import com.questionnairepatients.dto.patient.PatientUpdateRequestDTO;
import com.questionnairepatients.exception.ResourceConflictException;
import com.questionnairepatients.exception.ResourceNotFoundException;
import com.questionnairepatients.mapper.PatientMapper;
import com.questionnairepatients.model.entity.Patient;
import com.questionnairepatients.repository.EstablishmentRepository;
import com.questionnairepatients.repository.ParticipationRepository;
import com.questionnairepatients.repository.PatientRepository;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    private static final String PATIENT_ID = "670000000000000000000001";
    private static final String TOULOUSE_ID = "650000000000000000000001";
    private static final String MONTAUBAN_ID = "650000000000000000000002";

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private EstablishmentRepository establishmentRepository;

    @Mock
    private ParticipationRepository participationRepository;

    @Mock
    private PatientMapper patientMapper;

    @InjectMocks
    private PatientService patientService;

    private Patient patient;
    private PatientResponseDTO patientResponse;

    @BeforeEach
    void setUp() {
        // patient enregistré, identique au patient Martin du seed
        patient = new Patient();
        patient.setId(PATIENT_ID);
        patient.setFirstName("Camille");
        patient.setLastName("Martin");
        patient.setService("Cardiologie");
        patient.setEstablishmentId(TOULOUSE_ID);

        patientResponse = new PatientResponseDTO();
    }

    // création

    @Test
    void createPatientShouldSavePatientWhenEstablishmentExists() {
        // arrange
        PatientRequestDTO request = new PatientRequestDTO();
        request.setEstablishmentId(TOULOUSE_ID);

        when(establishmentRepository.existsById(TOULOUSE_ID)).thenReturn(true);
        when(patientMapper.toEntity(request)).thenReturn(patient);
        when(patientRepository.save(patient)).thenReturn(patient);
        when(patientMapper.toResponseDTO(patient)).thenReturn(patientResponse);

        // act
        PatientResponseDTO result = patientService.createPatient(request);

        // assert : le patient est enregistré et le DTO du patient enregistré est renvoyé
        assertThat(result).isSameAs(patientResponse);
    }

    @Test
    void createPatientShouldThrowExceptionWhenEstablishmentDoesNotExist() {
        // arrange
        PatientRequestDTO request = new PatientRequestDTO();
        request.setEstablishmentId(TOULOUSE_ID);

        when(establishmentRepository.existsById(TOULOUSE_ID)).thenReturn(false);

        // act & assert
        assertThatThrownBy(() -> patientService.createPatient(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Établissement introuvable avec l'identifiant : " + TOULOUSE_ID);

        // vérification qu'aucun patient n'est converti ni enregistré
        verifyNoInteractions(patientMapper);
        verify(patientRepository, never()).save(any(Patient.class));
    }

    // consultation

    @Test
    void getPatientByIdShouldReturnPatientWhenPatientExists() {
        // arrange
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(patientMapper.toResponseDTO(patient)).thenReturn(patientResponse);

        // act
        PatientResponseDTO result = patientService.getPatientById(PATIENT_ID);

        // assert
        assertThat(result).isSameAs(patientResponse);
    }

    @Test
    void getPatientByIdShouldThrowExceptionWhenPatientDoesNotExist() {
        // arrange
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.empty());

        // act & assert
        assertThatThrownBy(() -> patientService.getPatientById(PATIENT_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Patient introuvable avec l'identifiant : " + PATIENT_ID);

        verifyNoInteractions(patientMapper);
    }

    @Test
    void getPatientsShouldReturnMappedPage() {
        // arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<@NonNull Patient> patients = new PageImpl<>(List.of(patient), pageable, 1);

        when(patientRepository.search(TOULOUSE_ID, "Cardiologie", "Martin", pageable)).thenReturn(patients);
        when(patientMapper.toResponseDTO(patient)).thenReturn(patientResponse);

        // act
        Page<@NonNull PatientResponseDTO> result =
                patientService.getPatients(TOULOUSE_ID, "Cardiologie", "Martin", pageable);

        // assert : les filtres sont transmis au repository et chaque patient est converti
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).containsExactly(patientResponse);
    }

    @Test
    void getPatientsShouldReturnEmptyPageWhenEstablishmentIdIsInvalid() {
        // arrange
        Pageable pageable = PageRequest.of(0, 10);

        // act
        Page<@NonNull PatientResponseDTO> result = patientService.getPatients("abc", null, null, pageable);

        // assert : page vide, sans requête en base
        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(patientRepository);
    }

    // modification

    @Test
    void updatePatientShouldSavePatientWhenValuesHaveChanged() {
        // arrange : le service change, l'établissement reste le même
        PatientUpdateRequestDTO request = updateRequest("Chirurgie", TOULOUSE_ID);

        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(patientRepository.save(patient)).thenReturn(patient);
        when(patientMapper.toResponseDTO(patient)).thenReturn(patientResponse);

        // act
        PatientResponseDTO result = patientService.updatePatient(PATIENT_ID, request);

        // assert
        assertThat(result).isSameAs(patientResponse);
        verify(patientMapper).updateEntity(patient, request);
        verifyNoInteractions(establishmentRepository);
    }

    @Test
    void updatePatientShouldSavePatientWhenNewEstablishmentExists() {
        // arrange : le patient change d'établissement
        PatientUpdateRequestDTO request = updateRequest("Cardiologie", MONTAUBAN_ID);

        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(establishmentRepository.existsById(MONTAUBAN_ID)).thenReturn(true);
        when(patientRepository.save(patient)).thenReturn(patient);
        when(patientMapper.toResponseDTO(patient)).thenReturn(patientResponse);

        // act
        PatientResponseDTO result = patientService.updatePatient(PATIENT_ID, request);

        // assert
        assertThat(result).isSameAs(patientResponse);
        verify(patientMapper).updateEntity(patient, request);
    }

    @Test
    void updatePatientShouldNotSaveWhenValuesHaveNotChanged() {
        // arrange : mêmes valeurs que le patient enregistré
        PatientUpdateRequestDTO request = updateRequest("Cardiologie", TOULOUSE_ID);

        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(patientMapper.toResponseDTO(patient)).thenReturn(patientResponse);

        // act
        PatientResponseDTO result = patientService.updatePatient(PATIENT_ID, request);

        // assert : le patient actuel est renvoyé, sans écriture en base
        assertThat(result).isSameAs(patientResponse);
        verify(patientRepository, never()).save(any(Patient.class));
        verify(patientMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updatePatientShouldThrowExceptionWhenNewEstablishmentDoesNotExist() {
        // arrange
        PatientUpdateRequestDTO request = updateRequest("Cardiologie", MONTAUBAN_ID);

        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(establishmentRepository.existsById(MONTAUBAN_ID)).thenReturn(false);

        // act & assert
        assertThatThrownBy(() -> patientService.updatePatient(PATIENT_ID, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Établissement introuvable avec l'identifiant : " + MONTAUBAN_ID);

        verify(patientRepository, never()).save(any(Patient.class));
        verify(patientMapper, never()).updateEntity(any(), any());
    }

    // suppression

    @Test
    void deletePatientShouldDeletePatientWhenNoParticipationsExist() {
        // arrange
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(participationRepository.existsByPatientId(PATIENT_ID)).thenReturn(false);

        // act
        patientService.deletePatient(PATIENT_ID);

        // assert
        verify(patientRepository).delete(patient);
    }

    @Test
    void deletePatientShouldThrowConflictWhenPatientHasParticipations() {
        // arrange
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(participationRepository.existsByPatientId(PATIENT_ID)).thenReturn(true);

        // act & assert
        assertThatThrownBy(() -> patientService.deletePatient(PATIENT_ID))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessage("Impossible de supprimer le patient " + PATIENT_ID + " : il a des participations enregistrées");

        verify(patientRepository, never()).delete(any(Patient.class));
    }

    @Test
    void deletePatientShouldThrowExceptionWhenPatientDoesNotExist() {
        // arrange
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.empty());

        // act & assert
        assertThatThrownBy(() -> patientService.deletePatient(PATIENT_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        // la présence de participations n'est même pas vérifiée
        verifyNoInteractions(participationRepository);
        verify(patientRepository, never()).delete(any(Patient.class));
    }

    // utilitaires

    // demande de modification du patient Martin, avec le service et l'établissement donnés
    private PatientUpdateRequestDTO updateRequest(String service, String establishmentId) {
        PatientUpdateRequestDTO request = new PatientUpdateRequestDTO();
        request.setFirstName("Camille");
        request.setLastName("Martin");
        request.setService(service);
        request.setEstablishmentId(establishmentId);

        return request;
    }

}