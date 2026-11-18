package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.UsuarioEquipo;
import com.sprintbuilder.dto.UsuarioEquipoRequestDTO;
import com.sprintbuilder.dto.UsuarioEquipoResponseDTO;

@Component
public class UsuarioEquipoMapper {

    public UsuarioEquipoResponseDTO toResponseDTO(UsuarioEquipo entity) {
        if (entity == null) {
            return null;
        }

        Long idUsuario = (entity.getUsuario() != null)
            ? entity.getUsuario().getId()
            : null;

        Long idEquipo = (entity.getEquipo() != null)
            ? entity.getEquipo().getId()
            : null;

        return new UsuarioEquipoResponseDTO(
            entity.getId(),
            idUsuario,
            idEquipo,
            entity.getRol()
        );
    }

    public List<UsuarioEquipoResponseDTO> toResponseDTOList(List<UsuarioEquipo> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public UsuarioEquipo toEntity(UsuarioEquipoRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        UsuarioEquipo entity = new UsuarioEquipo();
        entity.setRol(requestDTO.rol());

        return entity;
    }
}