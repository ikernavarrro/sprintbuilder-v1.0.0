package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Tablero;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.dto.TableroRequestDTO;
import com.sprintbuilder.dto.TableroResponseDTO;

@Component
public class TableroMapper {

    public TableroResponseDTO toResponseDTO(Tablero entity) {
        if (entity == null) {
            return null;
        }

        Long idEquipo = (entity.getEquipo() != null)
            ? entity.getEquipo().getId()
            : null;

        return new TableroResponseDTO(
            entity.getId(),
            entity.getTitulo(),
            entity.getDescripcion(),
            entity.getFechaInicio(),
            entity.getFechaFin(),
            entity.getFechaActualizacion(),
            entity.getEstado(),
            idEquipo
        );
    }

    public List<TableroResponseDTO> toResponseDTOList(List<Tablero> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public Tablero toEntity(TableroRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        Tablero entity = new Tablero();
        entity.setTitulo(requestDTO.titulo());
        entity.setDescripcion(requestDTO.descripcion());
        entity.setFechaInicio(requestDTO.fechaInicio());
        entity.setFechaFin(requestDTO.fechaFin());
        entity.setEstado(requestDTO.estado() != null ? requestDTO.estado() : EstadoTablero.ACTIVO);

        return entity;
    }
}