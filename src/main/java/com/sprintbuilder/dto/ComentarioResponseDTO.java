package com.sprintbuilder.dto;

import java.time.LocalDateTime;

public record ComentarioResponseDTO(
    Long id,
    String texto,
    LocalDateTime fechaPublicacion,
    LocalDateTime fechaEdicion,
    Long idUsuarioAutor,
    String nombreUsuarioAutor,
    Long idTarea
) {}