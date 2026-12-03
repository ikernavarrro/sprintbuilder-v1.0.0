package com.sprintbuilder.dto;

import java.time.LocalDateTime;

public record MensajeResponseDTO(
    Long id,
    String texto,
    LocalDateTime fechaPublicacion,
    LocalDateTime fechaEdicion,
    Long idUsuarioAutor,
    String nombreUsuarioAutor,
    Long idEquipo,
    Long idTareaEtiquetada,
    String nombreTareaEtiquetada
) {}