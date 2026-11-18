package com.sprintbuilder.dto;

import java.time.LocalDate;

import com.sprintbuilder.domain.enums.EstadoTablero;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TableroRequestDTO(
    @NotBlank(message = "El título del tablero es obligatorio")
    @Size(max = 150, message = "El título no puede superar los 150 caracteres")
    String titulo,

    String descripcion,

    LocalDate fechaInicio,

    LocalDate fechaFin,

    EstadoTablero estado,

    @NotNull(message = "El identificador del equipo es obligatorio")
    Long idEquipo
) {}