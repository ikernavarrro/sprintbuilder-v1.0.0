package com.sprintbuilder.dto;

import com.sprintbuilder.domain.Fase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FaseRequestDTO(
		@Size(min = 1, max = 80, message = "El nombre de la fase debe tener entre 1 y 80 caracteres")
		@NotBlank
		String nombre,
		
		@NotNull(message = "El identificador de la entidad relacionada es obligatorio")
		Fase id
) {}
