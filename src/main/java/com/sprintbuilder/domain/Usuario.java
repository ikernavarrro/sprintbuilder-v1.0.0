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
import jakarta.persistence.UniqueConstraint;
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
@Table(
    name = "usuarios",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_usuarios_email", columnNames = {"email"}),
        @UniqueConstraint(name = "uq_usuarios_google_id", columnNames = {"google_id"})
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario", nullable = false, updatable = false)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank
    @Email
    @Size(max = 255)
    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Size(max = 128)
    @Column(name = "google_id", nullable = true, unique = true, length = 128)
    private String googleId;

    @Size(max = 255)
    @Column(name = "hash", nullable = true, length = 255)
    private String hash;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "proveedor", nullable = false, length = 20)
    private Proveedor proveedor = Proveedor.LOCAL;

    @NotBlank
    @Size(max = 100)
    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Size(max = 150)
    @Column(name = "apellidos", nullable = true, length = 150)
    private String apellidos;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "rol_sistema", nullable = false, length = 20)
    private RolSistema rolSistema = RolSistema.USUARIO;

    @NotNull
    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    @Size(max = 500)
    @Column(name = "avatar_url", nullable = true, length = 500)
    private String avatarUrl;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "ultimo_acceso", nullable = true)
    private LocalDateTime ultimoAcceso;

    // Relación 1:N "Notifica"
    @OneToMany(
        mappedBy = "usuario",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Notificacion> notificaciones = new ArrayList<>();

    // Relación 1:N "Crea"
    @OneToMany(
        mappedBy = "usuarioCreador",
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Equipo> equiposCreados = new ArrayList<>();

    // Relación N:M "Pertenece"
    @OneToMany(
        mappedBy = "usuario",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<UsuarioEquipo> equipos = new ArrayList<>();

    // Relación 1:N "Asignado"
    @OneToMany(
        mappedBy = "usuarioAsignado",
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Tarea> tareas = new ArrayList<>();

    // Relación 1:N "Publica"
    @OneToMany(
        mappedBy = "usuarioAutor",
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Comentario> comentarios = new ArrayList<>();

    // Relación 1:N "Mandan"
    @OneToMany(
        mappedBy = "usuarioAutor",
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Mensaje> mensajes = new ArrayList<>();
}