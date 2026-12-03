package com.sprintbuilder.dto;

import java.time.LocalDateTime;

import com.sprintbuilder.domain.enums.TipoNotificacion;

public record NotificacionResponseDTO(
    Long id,
    TipoNotificacion tipo,
    String mensaje,
    LocalDateTime fechaNotificacion,
    Boolean leido,
    Long idUsuario
) {}