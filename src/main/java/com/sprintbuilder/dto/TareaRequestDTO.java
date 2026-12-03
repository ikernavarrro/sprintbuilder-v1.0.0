package com.sprintbuilder.dto;

import java.time.LocalDateTime;

import com.sprintbuilder.domain.enums.Prioridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TareaRequestDTO(
    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 200, message = "Longitud debe tener entre 2 y 200 caracteres")
    String nombre,

    String descripcion,

    Prioridad prioridad,

    LocalDateTime fechaLimite,

    @Positive(message = "El orden debe ser mayor que cero")
    Integer orden,

    @NotNull(message = "El identificador del grupo tarea es obligatorio")
    Long idGrupoTarea,

    @NotNull(message = "El identificador de la fase es obligatorio")
    Long idFase,

    Long idUsuarioAsignado,

    Long idTareaPadre
) {}