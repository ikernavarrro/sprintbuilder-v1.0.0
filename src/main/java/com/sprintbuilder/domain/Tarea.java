package com.sprintbuilder.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.sprintbuilder.domain.enums.Prioridad;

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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "TAREAS")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString

public class Tarea {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_tarea", nullable = false, updatable = false)
	@EqualsAndHashCode.Include
	private Long id;
	
	@NotBlank
	@Size(max = 200)
	@Column(name = "nombre", nullable = false, length = 200)
	private String nombre;
	
	@Column(name = "descripcion", columnDefinition = "TEXT")
	private String descripcion;
	
	@Enumerated(EnumType.STRING)
	@Column(name = "prioridad", length = 20)
	private Prioridad prioridad;
	
	@CreationTimestamp
	@Column(name = "fecha_creacion", nullable = false, updatable = false)
	private LocalDateTime fechaCreacion;
	
	@Column(name = "fecha_limite")
	private LocalDateTime fechaLimite;
	
	@UpdateTimestamp
	@Column(name = "fecha_actualizacion", nullable = false)
	private LocalDateTime fechaActualizacion;
	
	@Column(name = "fecha_completada")
	private LocalDateTime fechaCompletada;
	
	@NotNull
	@Positive
	@Column(name = "orden", nullable = false)
	private Integer orden = 1;
	
	@ManyToOne(fetch = FetchType.LAZY, optional = true)
	@JoinColumn(name = "id_usuario", nullable = true )
	private Usuario usuarioAsignado;
	
	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_grupo_tarea", nullable = false)
	private GrupoTarea grupoTarea;
	
	@NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fase", nullable = false)
	private Fase fase;
	
	//Pendiente Iñigo -> mappedBy relacion unaria
	@ManyToOne(fetch = FetchType.LAZY, optional = true)
	@JoinColumn(name = "id_tarea_padre", nullable = true)
	private Tarea tareaPadre;
	
	@OneToMany(mappedBy = "tareaPadre", fetch = FetchType.LAZY)
	@ToString.Exclude
	private List<Tarea> subtareas = new ArrayList<>();
	
	
}
