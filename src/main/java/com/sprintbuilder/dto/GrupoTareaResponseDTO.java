package com.sprintbuilder.dto;

import java.time.LocalDateTime;

public record GrupoTareaResponseDTO(
    Long id,
    String nombre,
    String descripcion,
    LocalDateTime fechaActualizacion
) {}