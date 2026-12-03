package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.TablerosFases;
import com.sprintbuilder.dto.TablerosFasesRequestDTO;
import com.sprintbuilder.dto.TablerosFasesResponseDTO;

@Component
public class TablerosFasesMapper {

    public TablerosFasesResponseDTO toResponseDTO(TablerosFases entity) {
        if (entity == null) {
            return null;
        }

        Long idTablero = (entity.getTablero() != null)
            ? entity.getTablero().getId()
            : null;

        Long idFase = (entity.getFase() != null)
            ? entity.getFase().getId()
            : null;

        return new TablerosFasesResponseDTO(
            entity.getId(),
            idTablero,
            idFase,
            entity.getLimiteWip(),
            entity.getOrden()
        );
    }

    public List<TablerosFasesResponseDTO> toResponseDTOList(List<TablerosFases> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public TablerosFases toEntity(TablerosFasesRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }

        TablerosFases entity = new TablerosFases();
        entity.setLimiteWip(requestDTO.limiteWip());
        entity.setOrden(requestDTO.orden() != null ? requestDTO.orden() : 1);

        return entity;
    }
}