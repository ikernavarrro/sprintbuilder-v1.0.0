package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Tarea;
import com.sprintbuilder.dto.TareaRequestDTO;
import com.sprintbuilder.dto.TareaResponseDTO;

@Component
public class TareaMapper {

    public TareaResponseDTO toResponseDTO(Tarea entity) {
        if (entity == null) {
            return null;
        }

        Long idUsuarioAsignado = null;
        String nombreUsuarioAsignado = null;
        if (entity.getUsuarioAsignado() != null) {
            idUsuarioAsignado = entity.getUsuarioAsignado().getId();
            String apellidos = entity.getUsuarioAsignado().getApellidos();
            nombreUsuarioAsignado = entity.getUsuarioAsignado().getNombre()
                + (apellidos != null && !apellidos.isBlank() ? " " + apellidos : "");
        }

        Long idGrupoTarea = (entity.getGrupoTarea() != null) ? entity.getGrupoTarea().getId() : null;
        String nombreGrupoTarea = (entity.getGrupoTarea() != null) ? entity.getGrupoTarea().getNombre() : null;

        Long idFase = (entity.getFase() != null) ? entity.getFase().getId() : null;
        String nombreFase = (entity.getFase() != null) ? entity.getFase().getNombre() : null;

        Long idTareaPadre = (entity.getTareaPadre() != null) ? entity.getTareaPadre().getId() : null;

        return new TareaResponseDTO(
            entity.getId(),
            entity.getNombre(),
            entity.getDescripcion(),
            entity.getPrioridad(),
            entity.getFechaCreacion(),
            entity.getFechaLimite(),
            entity.getFechaActualizacion(),
            entity.getFechaCompletada(),
            entity.getOrden(),
            idUsuarioAsignado,
            nombreUsuarioAsignado,
            idGrupoTarea,
            nombreGrupoTarea,
            idFase,
            nombreFase,
            idTareaPadre
        );
    }

    public List<TareaResponseDTO> toResponseDTOList(List<Tarea> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public Tarea toEntity(TareaRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        Tarea entity = new Tarea();
        entity.setNombre(requestDTO.nombre());
        entity.setDescripcion(requestDTO.descripcion());
        entity.setPrioridad(requestDTO.prioridad());
        entity.setFechaLimite(requestDTO.fechaLimite());
        entity.setOrden(requestDTO.orden() != null ? requestDTO.orden() : 1);

        return entity;
    }
}