package com.questionnairepatients.mapper;

import com.questionnairepatients.configuration.ModelMapperConfig;
import com.questionnairepatients.dto.patient.PatientRequestDTO;
import com.questionnairepatients.dto.patient.PatientResponseDTO;
import com.questionnairepatients.dto.patient.PatientUpdateRequestDTO;
import com.questionnairepatients.model.entity.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PatientMapperTest {

    private static final String PATIENT_ID = "670000000000000000000001";
    private static final String TOULOUSE_ID = "650000000000000000000001";
    private static final String MONTAUBAN_ID = "650000000000000000000002";

    private PatientMapper patientMapper;

    @BeforeEach
    void setUp() {
        ModelMapper modelMapper = new ModelMapperConfig().modelMapper();
        patientMapper = new PatientMapper(modelMapper);
    }

    @Test
    void toEntityShouldMapRequestDTO() {
        // arrange
        PatientRequestDTO requestDTO = createPatientRequestDTO();

        // act
        Patient patient = patientMapper.toEntity(requestDTO);

        // assert
        assertThat(patient.getFirstName()).isEqualTo(requestDTO.getFirstName());
        assertThat(patient.getLastName()).isEqualTo(requestDTO.getLastName());
        assertThat(patient.getService()).isEqualTo(requestDTO.getService());
        assertThat(patient.getEstablishmentId()).isEqualTo(requestDTO.getEstablishmentId());

        // les champs générés ne doivent pas être repris de la requête
        assertThat(patient.getId()).isNull();
        assertThat(patient.getCreatedAt()).isNull();
        assertThat(patient.getUpdatedAt()).isNull();
    }

    @Test
    void toResponseDTOShouldMapPatientFields() {
        // arrange
        Patient patient = createPatient();

        // act
        PatientResponseDTO responseDTO = patientMapper.toResponseDTO(patient);

        // assert
        assertThat(responseDTO.getId()).isEqualTo(patient.getId());
        assertThat(responseDTO.getFirstName()).isEqualTo(patient.getFirstName());
        assertThat(responseDTO.getLastName()).isEqualTo(patient.getLastName());
        assertThat(responseDTO.getService()).isEqualTo(patient.getService());
        assertThat(responseDTO.getEstablishmentId()).isEqualTo(patient.getEstablishmentId());
        assertThat(responseDTO.getCreatedAt()).isEqualTo(patient.getCreatedAt());
        assertThat(responseDTO.getUpdatedAt()).isEqualTo(patient.getUpdatedAt());
    }

    @Test
    void updateEntityShouldUpdateEditableFieldsWithoutModifyingGeneratedFields() {
        // arrange
        Patient patient = createPatient();

        String id = patient.getId();
        Instant createdAt = patient.getCreatedAt();
        Instant updatedAt = patient.getUpdatedAt();

        // le patient change de service et d'établissement
        PatientUpdateRequestDTO requestDTO = new PatientUpdateRequestDTO();
        requestDTO.setFirstName("Camille");
        requestDTO.setLastName("Martin");
        requestDTO.setService("Chirurgie");
        requestDTO.setEstablishmentId(MONTAUBAN_ID);

        // act
        patientMapper.updateEntity(patient, requestDTO);

        // assert
        assertThat(patient.getFirstName()).isEqualTo(requestDTO.getFirstName());
        assertThat(patient.getLastName()).isEqualTo(requestDTO.getLastName());
        assertThat(patient.getService()).isEqualTo(requestDTO.getService());
        assertThat(patient.getEstablishmentId()).isEqualTo(requestDTO.getEstablishmentId());

        // la modification doit conserver les champs générés
        assertThat(patient.getId()).isEqualTo(id);
        assertThat(patient.getCreatedAt()).isEqualTo(createdAt);
        assertThat(patient.getUpdatedAt()).isEqualTo(updatedAt);
    }

    // nouveau patient à créer
    private PatientRequestDTO createPatientRequestDTO() {
        PatientRequestDTO requestDTO = new PatientRequestDTO();
        requestDTO.setFirstName("Jean");
        requestDTO.setLastName("Dupont");
        requestDTO.setService("Cardiologie");
        requestDTO.setEstablishmentId(TOULOUSE_ID);

        return requestDTO;
    }

    // patient enregistré, identique au patient Martin du seed
    private Patient createPatient() {
        Patient patient = new Patient();
        patient.setId(PATIENT_ID);
        patient.setFirstName("Camille");
        patient.setLastName("Martin");
        patient.setService("Cardiologie");
        patient.setEstablishmentId(TOULOUSE_ID);
        patient.setCreatedAt(Instant.parse("2026-01-05T08:00:00Z"));
        patient.setUpdatedAt(Instant.parse("2026-01-05T08:00:00Z"));

        return patient;
    }

}