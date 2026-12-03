package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.GrupoTarea;
import com.sprintbuilder.dto.GrupoTareaRequestDTO;
import com.sprintbuilder.dto.GrupoTareaResponseDTO;

@Component
public class GrupoTareaMapper {

    public GrupoTareaResponseDTO toResponseDTO(GrupoTarea entity) {
        if (entity == null) {
            return null;
        }

        return new GrupoTareaResponseDTO(
            entity.getId(),
            entity.getNombre(),
            entity.getDescripcion(),
            entity.getFechaActualizacion()
        );
    }

    public List<GrupoTareaResponseDTO> toResponseDTOList(List<GrupoTarea> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public GrupoTarea toEntity(GrupoTareaRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        GrupoTarea entity = new GrupoTarea();
        entity.setNombre(requestDTO.nombre());
        entity.setDescripcion(requestDTO.descripcion());

        return entity;
    }
}