package com.sprintbuilder.dto;

import java.time.LocalDateTime;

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
	    LocalDateTime ultimoAcceso) {
}
