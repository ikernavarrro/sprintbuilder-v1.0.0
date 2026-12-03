package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Comentario;
import com.sprintbuilder.dto.ComentarioRequestDTO;
import com.sprintbuilder.dto.ComentarioResponseDTO;

@Component
public class ComentarioMapper {

    public ComentarioResponseDTO toResponseDTO(Comentario entity) {
        if (entity == null) {
            return null;
        }

        Long idUsuarioAutor = null;
        String nombreUsuarioAutor = null;
        if (entity.getUsuarioAutor() != null) {
            idUsuarioAutor = entity.getUsuarioAutor().getId();
            String apellidos = entity.getUsuarioAutor().getApellidos();
            nombreUsuarioAutor = entity.getUsuarioAutor().getNombre()
                + (apellidos != null && !apellidos.isBlank() ? " " + apellidos : "");
        }

        Long idTarea = (entity.getTarea() != null) ? entity.getTarea().getId() : null;

        return new ComentarioResponseDTO(
            entity.getId(),
            entity.getTexto(),
            entity.getFechaPublicacion(),
            entity.getFechaEdicion(),
            idUsuarioAutor,
            nombreUsuarioAutor,
            idTarea
        );
    }

    public List<ComentarioResponseDTO> toResponseDTOList(List<Comentario> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public Comentario toEntity(ComentarioRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        Comentario entity = new Comentario();
        entity.setTexto(requestDTO.texto());

        return entity;
    }
}