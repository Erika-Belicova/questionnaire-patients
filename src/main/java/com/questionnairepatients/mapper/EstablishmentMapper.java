package com.questionnairepatients.mapper;

import com.questionnairepatients.dto.establishment.EstablishmentResponseDTO;
import com.questionnairepatients.model.entity.Establishment;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

/**
 * Mapper chargé de convertir les entités établissement en DTO de réponse.
 */
@Component
public class EstablishmentMapper {

    private final ModelMapper modelMapper;

    public EstablishmentMapper(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    // convertit une entité établissement en DTO de réponse
    public EstablishmentResponseDTO toResponseDTO(Establishment establishment) {
        return modelMapper.map(establishment, EstablishmentResponseDTO.class);
    }

}