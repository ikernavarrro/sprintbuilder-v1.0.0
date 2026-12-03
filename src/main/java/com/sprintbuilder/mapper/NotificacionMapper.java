package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.dto.NotificacionRequestDTO;
import com.sprintbuilder.dto.NotificacionResponseDTO;

@Component
public class NotificacionMapper {

    public NotificacionResponseDTO toResponseDTO(Notificacion entity) {
        if (entity == null) {
            return null;
        }

        Long idUsuario = (entity.getUsuario() != null)
            ? entity.getUsuario().getId()
            : null;

        return new NotificacionResponseDTO(
            entity.getId(),
            entity.getTipo(),
            entity.getMensaje(),
            entity.getFechaNotificacion(),
            entity.getLeido(),
            idUsuario
        );
    }

    public List<NotificacionResponseDTO> toResponseDTOList(List<Notificacion> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public Notificacion toEntity(NotificacionRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        Notificacion entity = new Notificacion();
        entity.setTipo(requestDTO.tipo());
        entity.setMensaje(requestDTO.mensaje());
        entity.setLeido(requestDTO.leido() != null ? requestDTO.leido() : false);

        return entity;
    }
}