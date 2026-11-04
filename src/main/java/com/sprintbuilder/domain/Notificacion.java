package com.sprintbuilder.domain;

import java.sql.Date;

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
@Table(name = "idx_notificaciones_usuario_leido") // INDEX (id_usuario, leido) (idx_notificaciones_usuario_leido)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitInclude = true)
@ToString

public class Notificacion {
	
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pk_notificaciones", nullable = false, updatable = false)
    @EqualsAndHashCode.Include
	private Long id; // PRIMARY KEY, NOT NULL (pk_notificaciones)
	
	@Column(name = "ck_notificaciones_tipo", nullable = false)
	private TipoNotificacion tipo; // FOREIGN KEY, NOT NULL (ck_notificaciones_tipo)
	
	@Size(max = 500)
	@Column(name = "ck_notificaciones_mensaje_no_vacio", nullable = false)
	private String mensaje; // VARCHAR(500), NOT NULL (ck_notificaciones_mensaje_no_vacio)
	
	@CreationTimestamp
	@Column(name = "fecha_notificacion", nullable = false)
	private Date fechaNotificacion; //DATETIME
	
	@Column(name = "leido", nullable = false)
	private boolean leido; // BOOLEAN, NOT NULL, DEFAULT FALSE
	
	@NotNull
	@Enumerated(EnumType.STRING)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fk_notificaciones_usuario", nullable = false)
	private Usuario usuario; //FOREIGN KEY, NOT NULL (fk_notificaciones_usuario)
	
}
