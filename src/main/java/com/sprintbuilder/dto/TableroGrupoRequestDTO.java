package com.sprintbuilder.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TableroGrupoRequestDTO(
    @NotNull(message = "El identificador del tablero es obligatorio")
    Long idTablero,

    @NotNull(message = "El identificador del grupo de tareas es obligatorio")
    Long idGrupoTarea,

    @NotNull(message = "El orden es obligatorio")
    @Positive(message = "El orden debe ser mayor que cero")
    Integer orden
) {}