package com.sprintbuilder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ComentarioRequestDTO(
    @NotBlank(message = "El texto del comentario no puede estar vacío")
    String texto,

    @NotNull(message = "El identificador del usuario autor es obligatorio")
    Long idUsuarioAutor,

    @NotNull(message = "El identificador de la tarea es obligatorio")
    Long idTarea
) {}