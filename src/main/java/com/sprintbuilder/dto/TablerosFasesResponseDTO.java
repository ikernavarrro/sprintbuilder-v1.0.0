package com.sprintbuilder.dto;

public record TablerosFasesResponseDTO(
    Long id,
    Long idTablero,
    Long idFase,
    Integer limiteWip,
    Integer orden
) {}