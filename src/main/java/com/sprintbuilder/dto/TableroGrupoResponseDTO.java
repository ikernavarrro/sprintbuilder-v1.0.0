package com.sprintbuilder.dto;

public record TableroGrupoResponseDTO(
    Long id,
    Long idTablero,
    Long idGrupoTarea,
    Integer orden
) {}