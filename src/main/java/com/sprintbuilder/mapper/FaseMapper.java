package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Fase;
import com.sprintbuilder.dto.FaseRequestDTO;
import com.sprintbuilder.dto.FaseResponseDTO;

@Component
public class FaseMapper {

    public FaseResponseDTO toResponseDTO(Fase entity) {
        if (entity == null) {
            return null;
        }

        return new FaseResponseDTO(
            entity.getId(),
            entity.getNombre()
        );
    }

    public List<FaseResponseDTO> toResponseDTOList(List<Fase> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public Fase toEntity(FaseRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        Fase entity = new Fase();
        entity.setNombre(requestDTO.nombre());

        return entity;
    }
}