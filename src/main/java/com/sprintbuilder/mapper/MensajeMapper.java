package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Mensaje;
import com.sprintbuilder.dto.MensajeRequestDTO;
import com.sprintbuilder.dto.MensajeResponseDTO;

@Component
public class MensajeMapper {

    public MensajeResponseDTO toResponseDTO(Mensaje entity) {
        if (entity == null) {
            return null;
        }

        Long idUsuarioAutor = (entity.getUsuarioAutor() != null)
            ? entity.getUsuarioAutor().getId()
            : null;

        Long idEquipo = (entity.getEquipo() != null)
            ? entity.getEquipo().getId()
            : null;

        Long idTareaEtiquetada = (entity.getTareaEtiquetada() != null)
            ? entity.getTareaEtiquetada().getId()
            : null;

        return new MensajeResponseDTO(
            entity.getId(),
            entity.getTexto(),
            entity.getFechaPublicacion(),
            entity.getFechaEdicion(),
            idUsuarioAutor,
            idEquipo,
            idTareaEtiquetada
        );
    }

    public List<MensajeResponseDTO> toResponseDTOList(List<Mensaje> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public Mensaje toEntity(MensajeRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        Mensaje entity = new Mensaje();
        entity.setTexto(requestDTO.texto());

        return entity;
    }
}