package com.sprintbuilder.dto;

import java.time.LocalDateTime;

import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolSistema;

public record UsuarioResponseDTO(
    Long id,
    String email,
    String googleId,
    Proveedor proveedor,
    String nombre,
    String apellidos,
    RolSistema rolSistema,
    Boolean activo,
    String avatarUrl,
    LocalDateTime fechaCreacion,
    LocalDateTime ultimoAcceso
) {}