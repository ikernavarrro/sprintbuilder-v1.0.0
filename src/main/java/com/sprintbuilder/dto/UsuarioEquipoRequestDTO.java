package com.sprintbuilder.dto;

import com.sprintbuilder.domain.enums.RolEquipo;

import jakarta.validation.constraints.NotNull;

public record UsuarioEquipoRequestDTO(
    @NotNull(message = "El identificador del usuario es obligatorio")
    Long idUsuario,

    @NotNull(message = "El identificador del equipo es obligatorio")
    Long idEquipo,

    @NotNull(message = "El rol en el equipo es obligatorio")
    RolEquipo rol
) {}