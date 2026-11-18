package com.sprintbuilder.dto;

import java.time.LocalDateTime;

import com.sprintbuilder.domain.enums.EstadoEquipo;

public record EquipoResponseDTO(
    Long id,
    String nombre,
    String logoUrl,
    LocalDateTime fechaCreacion,
    EstadoEquipo estado,
    Long idUsuarioCreador
) {}