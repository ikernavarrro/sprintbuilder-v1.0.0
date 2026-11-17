package com.sprintbuilder.dto;

import com.sprintbuilder.domain.Fase;

public record FaseResponseDTO(
		String nombre,
		Fase id
) {}
