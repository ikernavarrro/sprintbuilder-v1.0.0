package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.TableroGrupo;
import com.sprintbuilder.dto.TableroGrupoRequestDTO;
import com.sprintbuilder.dto.TableroGrupoResponseDTO;

@Component
public class TableroGrupoMapper {

    public TableroGrupoResponseDTO toResponseDTO(TableroGrupo entity) {
        if (entity == null) {
            return null;
        }

        Long idTablero = (entity.getTablero() != null)
            ? entity.getTablero().getId()
            : null;

        Long idGrupoTarea = (entity.getGrupoTarea() != null)
            ? entity.getGrupoTarea().getId()
            : null;

        return new TableroGrupoResponseDTO(
            entity.getId(),
            idTablero,
            idGrupoTarea,
            entity.getOrden()
        );
    }

    public List<TableroGrupoResponseDTO> toResponseDTOList(List<TableroGrupo> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public TableroGrupo toEntity(TableroGrupoRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        TableroGrupo entity = new TableroGrupo();
        entity.setOrden(requestDTO.orden() != null ? requestDTO.orden() : 1);

        return entity;
    }
}