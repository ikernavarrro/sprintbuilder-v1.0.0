package com.sprintbuilder.dto;

import com.sprintbuilder.domain.enums.RolEquipo;

public record UsuarioEquipoResponseDTO(
    Long id,
    Long idUsuario,
    Long idEquipo,
    RolEquipo rol
) {}