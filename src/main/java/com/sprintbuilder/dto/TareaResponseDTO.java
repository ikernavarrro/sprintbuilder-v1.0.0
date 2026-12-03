package com.sprintbuilder.dto;

import java.time.LocalDateTime;

import com.sprintbuilder.domain.enums.Prioridad;

public record TareaResponseDTO(
    Long id,
    String nombre,
    String descripcion,
    Prioridad prioridad,
    LocalDateTime fechaCreacion,
    LocalDateTime fechaLimite,
    LocalDateTime fechaActualizacion,
    LocalDateTime fechaCompletada,
    Integer orden,
    Long idUsuarioAsignado,
    String nombreUsuarioAsignado,
    Long idGrupoTarea,
    String nombreGrupoTarea,
    Long idFase,
    String nombreFase,
    Long idTareaPadre
) {}