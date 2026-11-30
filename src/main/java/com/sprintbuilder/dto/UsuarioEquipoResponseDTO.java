package com.sprintbuilder.dto;

import com.sprintbuilder.domain.enums.RolEquipo;

public record UsuarioEquipoResponseDTO(
    Long id,
    Long idUsuario,
    String nombreUsuario,
    String emailUsuario,
    Long idEquipo,
    RolEquipo rol
) {}