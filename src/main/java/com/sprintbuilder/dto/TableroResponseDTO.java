package com.sprintbuilder.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sprintbuilder.domain.enums.EstadoTablero;

public record TableroResponseDTO(
    Long id,
    String titulo,
    String descripcion,
    LocalDate fechaInicio,
    LocalDate fechaFin,
    LocalDateTime fechaActualizacion,
    EstadoTablero estado,
    Long idEquipo
) {}