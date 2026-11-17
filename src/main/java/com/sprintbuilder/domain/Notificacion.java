package com.sprintbuilder.domain;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.sprintbuilder.domain.enums.TipoNotificacion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;


@Entity
@Table(name = "notificaciones", 
indexes = {
		@Index(name = "idx_notificaciones_usuario_leido", columnList = "id_usuario, leido")
		}
) // INDEX (id_usuario, leido) (idx_notificaciones_usuario_leido)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString

public class Notificacion {
	
	@Id
	@NotNull
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notificacion", nullable = false, updatable = false)
    @EqualsAndHashCode.Include
	private Long id; // PRIMARY KEY, NOT NULL (pk_notificaciones)
	
	@NotNull
	@Column(name = "tipo", nullable = false, updatable = false)
	@Enumerated(EnumType.STRING)
	private TipoNotificacion tipo; // FOREIGN KEY, NOT NULL (ck_notificaciones_tipo)
	
	@Size(max = 500)
	@NotNull
	@Column(name = "mensaje", nullable = false, updatable = false)
	private String mensaje; // VARCHAR(500), NOT NULL (ck_notificaciones_mensaje_no_vacio)
	
	@CreationTimestamp
	@NotNull
	@Column(name = "fecha_notificacion", nullable = false, updatable = false)
	private LocalDateTime fechaNotificacion; //DATETIME
	
	@NotNull
	@Column(name = "leido", nullable = false, updatable = false)
	private boolean leido; // BOOLEAN, NOT NULL, DEFAULT FALSE
	
	@NotNull
	@Enumerated(EnumType.STRING)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false, updatable = false)
	private Usuario usuario; //FOREIGN KEY, NOT NULL (fk_notificaciones_usuario)
	
}
