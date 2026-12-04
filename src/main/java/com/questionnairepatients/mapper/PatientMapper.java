package com.questionnairepatients.mapper;

import com.questionnairepatients.dto.patient.PatientRequestDTO;
import com.questionnairepatients.dto.patient.PatientResponseDTO;
import com.questionnairepatients.dto.patient.PatientUpdateRequestDTO;
import com.questionnairepatients.model.entity.Patient;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

/**
 * Mapper chargé des conversions entre les entités patient et leurs DTO.
 * Gère la création, la modification et les réponses de l'API.
 */
@Component
public class PatientMapper {

    private final ModelMapper modelMapper;

    public PatientMapper(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    // convertit une entité Patient en PatientResponseDTO
    public PatientResponseDTO toResponseDTO(Patient patient) {
        return modelMapper.map(patient, PatientResponseDTO.class);
    }

    // convertit un PatientRequestDTO en entité Patient
    public Patient toEntity(PatientRequestDTO requestDTO) {
        return modelMapper.map(requestDTO, Patient.class);
    }

    // met à jour un Patient existant avec les valeurs du PatientUpdateRequestDTO
    // l'identifiant (généré par MongoDB) et les dates (horodatage automatique) ne sont jamais modifiés
    public void updateEntity(Patient patient, PatientUpdateRequestDTO requestDTO) {
        patient.setFirstName(requestDTO.getFirstName());
        patient.setLastName(requestDTO.getLastName());
        patient.setService(requestDTO.getService());
        patient.setEstablishmentId(requestDTO.getEstablishmentId());
    }

}