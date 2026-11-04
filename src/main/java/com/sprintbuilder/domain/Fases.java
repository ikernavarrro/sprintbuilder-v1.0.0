package com.sprintbuilder.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;



@Entity
@Table(name = "fases") // INDEX (id_usuario, leido) (idx_notificaciones_usuario_leido)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class Fases {
	@Id
	@NotNull
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_fase", nullable = false, updatable = false)
    @EqualsAndHashCode.Include
	private Long id; // PRIMARY KEY, NOT NULL (pk_fases)
	
	@Size(max = 80)
	@Column(name = "nombre", nullable = false)
	@EqualsAndHashCode.Include
	@NotBlank
	private String nombre; /* VARCHAR(80), NOT NULL, UNIQUE (uq_fases_nombre), 
	CHECK(CHAR_LENGTH(TRIM(nombre)) > 0) (ck_fases_nombre_no_vacio)*/
}
