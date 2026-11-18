package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Equipo;
import com.sprintbuilder.domain.enums.EstadoEquipo;
import com.sprintbuilder.dto.EquipoRequestDTO;
import com.sprintbuilder.dto.EquipoResponseDTO;

@Component
public class EquipoMapper {

    public EquipoResponseDTO toResponseDTO(Equipo entity) {
        if (entity == null) {
            return null;
        }

        Long idUsuarioCreador = (entity.getUsuarioCreador() != null)
            ? entity.getUsuarioCreador().getId()
            : null;

        return new EquipoResponseDTO(
            entity.getId(),
            entity.getNombre(),
            entity.getLogoUrl(),
            entity.getFechaCreacion(),
            entity.getEstado(),
            idUsuarioCreador
        );
    }

    public List<EquipoResponseDTO> toResponseDTOList(List<Equipo> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public Equipo toEntity(EquipoRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        Equipo entity = new Equipo();
        entity.setNombre(requestDTO.nombre());
        entity.setLogoUrl(requestDTO.logoUrl());
        entity.setEstado(requestDTO.estado() != null ? requestDTO.estado() : EstadoEquipo.ACTIVO);

        return entity;
    }
}