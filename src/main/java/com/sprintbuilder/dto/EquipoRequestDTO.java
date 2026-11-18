package com.sprintbuilder.dto;

import com.sprintbuilder.domain.enums.EstadoEquipo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EquipoRequestDTO(
    @NotBlank(message = "El nombre del equipo es obligatorio")
    @Size(max = 120, message = "El nombre del equipo no puede superar los 120 caracteres")
    String nombre,

    @Size(max = 500, message = "La URL del logo no puede superar los 500 caracteres")
    String logoUrl,

    EstadoEquipo estado,

    @NotNull(message = "El identificador del usuario creador es obligatorio")
    Long idUsuarioCreador
) {}