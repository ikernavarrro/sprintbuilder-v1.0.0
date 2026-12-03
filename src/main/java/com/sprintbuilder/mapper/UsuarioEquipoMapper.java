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

        Long idUsuario = null;
        String nombreUsuario = null;
        String emailUsuario = null;
        if (entity.getUsuario() != null) {
            idUsuario = entity.getUsuario().getId();
            String apellidos = entity.getUsuario().getApellidos();
            nombreUsuario = entity.getUsuario().getNombre()
                + (apellidos != null && !apellidos.isBlank() ? " " + apellidos : "");
            emailUsuario = entity.getUsuario().getEmail();
        }

        Long idEquipo = (entity.getEquipo() != null) ? entity.getEquipo().getId() : null;

        return new UsuarioEquipoResponseDTO(
            entity.getId(),
            idUsuario,
            nombreUsuario,
            emailUsuario,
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