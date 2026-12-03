package com.sprintbuilder.dto;

import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolSistema;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequestDTO(
    @NotBlank(message = "El email no puede estar vacío")
    @Email(message = "El formato del email no es válido")
    @Size(max = 255, message = "El email no puede superar los 255 caracteres")
    String email,

    @Size(max = 128, message = "El googleId no puede superar los 128 caracteres")
    String googleId,

    @Size(min = 8, max = 100, message = "La contraseña debe tener entre 8 y 100 caracteres")
    String password,

    @NotNull(message = "El proveedor es obligatorio")
    Proveedor proveedor,

    @NotBlank(message = "El nombre no puede estar vacío")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    String nombre,

    @Size(max = 150, message = "Los apellidos no pueden superar los 150 caracteres")
    String apellidos,

    RolSistema rolSistema,

    @Size(max = 500, message = "La URL del avatar no puede superar los 500 caracteres")
    String avatarUrl
) {}