package com.sprintbuilder.dto;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.enums.TipoNotificacion;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NotificacionRequestDTO(
	@NotNull(message = "El identificador de la entidad relacionada es obligatorio")
	Notificacion id,
	
	@NotNull(message = "El tipo de notificación es obligatorio")
	@Enumerated(EnumType.STRING)
	TipoNotificacion tipo,
	
	@Size(max = 500)
	@NotBlank(message = "El mensaje de la notificación no puede estar vacío")
	String mensaje,
	
	@CreationTimestamp
	@NotNull
	LocalDateTime fechaNotificacion,
	
	@NotNull
	boolean leido,
	
	@NotNull
	@Enumerated(EnumType.STRING)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
	Usuario usuario
) {}
