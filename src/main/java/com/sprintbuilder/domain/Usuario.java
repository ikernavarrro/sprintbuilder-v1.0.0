package com.sprintbuilder.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;

import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolSistema;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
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
@Table(name = "USUARIOS")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class Usuario {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_usuario",nullable = false, unique = true)
	@EqualsAndHashCode.Include
	private Long id;
	
	@Column(nullable = false, unique = true, length = 255)
	@Email
	@Size(max = 255)
	@NotBlank
	private String email;
	
	@Column(name = "google_id",nullable = true, unique = true, length = 128)
	@Size(max = 128)
	private String googleId;
	
	@Column(nullable = true, length = 255)
	@Size(max = 255)
	private String hash;
	
	@Column(nullable = false, length = 20)
	@Enumerated(EnumType.STRING)
	@NotNull
	private Proveedor proveedor = Proveedor.LOCAL;
	
	@Column(nullable = false, length = 100)
	@Size(max = 100)
	@NotBlank
	private String nombre;
	
	@Column(nullable = true, length = 150)
	@Size(max = 150)
	private String apellidos;
	
	@Column(name = "rol_sistema", nullable = false, length = 20)
	@Enumerated(EnumType.STRING)
	@NotNull
	private RolSistema rolSistema = RolSistema.USUARIO;
	
	@Column(nullable = false)
	@NotNull
	private Boolean activo = true;
	
	@Column(name = "avatar_url", nullable = true, length = 500)
	@Size(max = 500)
	private String avatarUrl;
	
	@Column(name = "fecha_creacion", nullable = false, updatable = false)
	@CreationTimestamp
	private LocalDateTime fechaCreacion;
	
	@Column(name = "ultimo_acceso", nullable = true)
	private LocalDateTime ultimoAcceso;
	
	// Relación 1:N "Notifica" (ON DELETE CASCADE en BD)
	@OneToMany(
	        mappedBy = "usuario",
	        cascade = CascadeType.ALL,
	        orphanRemoval = true,
	        fetch = FetchType.LAZY
	    )
	@ToString.Exclude
	private List<Notificacion> notificaciones = new ArrayList<>();
	
	// Relación 1:N "Mandan" (ON DELETE RESTRICT en BD)
	@OneToMany(
	        mappedBy = "usuarioAutor",
	        fetch = FetchType.LAZY
	    )
	@ToString.Exclude
	private List<Mensaje> mensajes = new ArrayList<>();
	
	// Relación 1:N "Publica" (ON DELETE RESTRICT en BD)
	@OneToMany(
	        mappedBy = "usuarioAutor",
	        fetch = FetchType.LAZY
	    )
	@ToString.Exclude
	private List<Comentario> comentarios = new ArrayList<>();
	
	// Relación 1:N "Asignado" (ON DELETE SET NULL en BD)
	@OneToMany(
	        mappedBy = "usuarioAsignado",
	        fetch = FetchType.LAZY
	    )
	@ToString.Exclude
	private List<Tarea> tareas = new ArrayList<>();
	
	// Relación N:M "Pertenece" vía tabla intermedia (ON DELETE CASCADE en BD)
	@OneToMany(
	        mappedBy = "usuario",
	        cascade = CascadeType.ALL,
	        orphanRemoval = true,
	        fetch = FetchType.LAZY
	    )
	@ToString.Exclude
	private List<UsuarioEquipo> equipos = new ArrayList<>();
	
}
