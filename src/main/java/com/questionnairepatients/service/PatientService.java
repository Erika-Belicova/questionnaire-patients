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
import org.bson.types.ObjectId;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Objects;

/**
 * Service de gestion des patients : création, consultation, modification et suppression.
 */
@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final EstablishmentRepository establishmentRepository;
    private final ParticipationRepository participationRepository;
    private final PatientMapper patientMapper;

    public PatientService(
            PatientRepository patientRepository,
            EstablishmentRepository establishmentRepository,
            ParticipationRepository participationRepository,
            PatientMapper patientMapper) {
        this.patientRepository = patientRepository;
        this.establishmentRepository = establishmentRepository;
        this.participationRepository = participationRepository;
        this.patientMapper = patientMapper;
    }

    // crée un patient après avoir vérifié que son établissement existe
    public PatientResponseDTO createPatient(PatientRequestDTO requestDTO) {
        if (!establishmentRepository.existsById(requestDTO.getEstablishmentId())) {
            throw new ResourceNotFoundException(
                    "Établissement introuvable avec l'identifiant : " + requestDTO.getEstablishmentId()
            );
        }

        Patient patient = patientMapper.toEntity(requestDTO);
        Patient savedPatient = patientRepository.save(patient);
        return patientMapper.toResponseDTO(savedPatient);
    }

    // renvoie un patient à partir de son identifiant
    public PatientResponseDTO getPatientById(String id) {
        Patient patient = findPatientById(id);
        return patientMapper.toResponseDTO(patient);
    }

    // renvoie une page de patients, filtrée selon les critères renseignés
    public Page<@NonNull PatientResponseDTO> getPatients(
            String establishmentId,
            String service,
            String name,
            Pageable pageable) {
        // un identifiant d'établissement mal formé ne peut correspondre à aucun patient
        if (StringUtils.hasText(establishmentId) && !ObjectId.isValid(establishmentId)) {
            return Page.empty(pageable);
        }

        return patientRepository.search(establishmentId, service, name, pageable)
                .map(patientMapper::toResponseDTO);
    }

    // modifie un patient uniquement si au moins un champ a changé
    public PatientResponseDTO updatePatient(String id, PatientUpdateRequestDTO requestDTO) {
        Patient patient = findPatientById(id);

        // vérifie si au moins un champ diffère des valeurs enregistrées
        boolean hasChanged =
                !Objects.equals(patient.getFirstName(), requestDTO.getFirstName())
                        || !Objects.equals(patient.getLastName(), requestDTO.getLastName())
                        || !Objects.equals(patient.getService(), requestDTO.getService())
                        || !Objects.equals(patient.getEstablishmentId(), requestDTO.getEstablishmentId());

        // évite une écriture inutile en base et une mise à jour de la date de modification
        if (!hasChanged) {
            return patientMapper.toResponseDTO(patient);
        }

        // vérifie le nouvel établissement lorsque la référence a changé
        if (!Objects.equals(patient.getEstablishmentId(), requestDTO.getEstablishmentId())
                && !establishmentRepository.existsById(requestDTO.getEstablishmentId())) {
            throw new ResourceNotFoundException(
                    "Établissement introuvable avec l'identifiant : " + requestDTO.getEstablishmentId()
            );
        }

        patientMapper.updateEntity(patient, requestDTO);
        Patient updatedPatient = patientRepository.save(patient);
        return patientMapper.toResponseDTO(updatedPatient);
    }

    // supprime un patient uniquement s'il n'a aucune participation
    public void deletePatient(String id) {
        Patient patient = findPatientById(id);

        if (participationRepository.existsByPatientId(id)) {
            throw new ResourceConflictException(
                    "Impossible de supprimer le patient " + id + " : il a des participations enregistrées"
            );
        }

        patientRepository.delete(patient);
    }

    // renvoie un patient ou lève une exception s'il n'existe pas
    private Patient findPatientById(String id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Patient introuvable avec l'identifiant : " + id
                ));
    }

}