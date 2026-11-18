package com.sprintbuilder.dto;

import com.sprintbuilder.domain.enums.TipoNotificacion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NotificacionRequestDTO(
    @NotNull(message = "El tipo de notificación es obligatorio")
    TipoNotificacion tipo,

    @NotBlank(message = "El mensaje de la notificación no puede estar vacío")
    @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres")
    String mensaje,

    Boolean leido,

    @NotNull(message = "El identificador del usuario destinatario es obligatorio")
    Long idUsuario
) {}