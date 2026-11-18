package com.sprintbuilder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MensajeRequestDTO(
    @NotBlank(message = "El texto del mensaje no puede estar vacío")
    String texto,

    @NotNull(message = "El identificador del usuario autor es obligatorio")
    Long idUsuarioAutor,

    @NotNull(message = "El identificador del equipo es obligatorio")
    Long idEquipo,

    Long idTareaEtiquetada
) {}