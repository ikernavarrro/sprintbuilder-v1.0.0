package com.sprintbuilder.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TablerosFasesRequestDTO(
    @NotNull(message = "El identificador del tablero es obligatorio")
    Long idTablero,

    @NotNull(message = "El identificador de la fase es obligatorio")
    Long idFase,

    @Positive(message = "El límite WIP debe ser mayor que cero")
    Integer limiteWip,

    @NotNull(message = "El orden es obligatorio")
    @Positive(message = "El orden debe ser mayor que cero")
    Integer orden
) {}