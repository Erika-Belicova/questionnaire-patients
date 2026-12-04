package com.questionnairepatients.mapper;

import com.questionnairepatients.configuration.ModelMapperConfig;
import com.questionnairepatients.dto.establishment.EstablishmentResponseDTO;
import com.questionnairepatients.model.entity.Establishment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import static org.assertj.core.api.Assertions.assertThat;

class EstablishmentMapperTest {

    private EstablishmentMapper establishmentMapper;

    @BeforeEach
    void setUp() {
        ModelMapper modelMapper = new ModelMapperConfig().modelMapper();
        establishmentMapper = new EstablishmentMapper(modelMapper);
    }

    @Test
    void toResponseDTOShouldMapEstablishmentFields() {
        // arrange
        Establishment establishment = createEstablishment();
        establishment.setId("650000000000000000000001");

        // act
        EstablishmentResponseDTO responseDTO =
                establishmentMapper.toResponseDTO(establishment);

        // assert
        assertThat(responseDTO.getId()).isEqualTo(establishment.getId());
        assertThat(responseDTO.getName()).isEqualTo(establishment.getName());
        assertThat(responseDTO.getCity()).isEqualTo(establishment.getCity());
    }

    // même établissement que le seed
    private Establishment createEstablishment() {
        Establishment establishment = new Establishment();
        establishment.setName("Clinique des Tilleuls");
        establishment.setCity("Toulouse");

        return establishment;
    }
    
}