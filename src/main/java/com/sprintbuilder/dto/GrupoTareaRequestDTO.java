package com.sprintbuilder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GrupoTareaRequestDTO(
    @NotBlank(message = "El nombre del grupo de tareas es obligatorio")
    @Size(max = 120, message = "El nombre no puede superar los 120 caracteres")
    String nombre,

    String descripcion
) {}