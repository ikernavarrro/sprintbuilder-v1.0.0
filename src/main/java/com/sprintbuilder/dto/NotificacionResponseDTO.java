package com.sprintbuilder.dto;

import java.time.LocalDateTime;

import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.enums.TipoNotificacion;

public record NotificacionResponseDTO(
		Notificacion id,
		TipoNotificacion tipo,
		String mensaje,
		LocalDateTime fechaNotificacion,
		boolean leido,
		Usuario usuario
) {}
