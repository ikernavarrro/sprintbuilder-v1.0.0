package com.sprintbuilder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FaseRequestDTO(
    @NotBlank(message = "El nombre de la fase no puede estar vacío")
    @Size(min = 1, max = 80, message = "El nombre de la fase debe tener entre 1 y 80 caracteres")
    String nombre
) {}