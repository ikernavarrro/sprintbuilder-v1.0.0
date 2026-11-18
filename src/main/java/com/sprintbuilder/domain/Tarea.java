package com.sprintbuilder.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.sprintbuilder.domain.enums.Prioridad;

import jakarta.persistence.CascadeType;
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
@Table(
    name = "tareas",
    indexes = {
        @Index(name = "idx_tareas_grupo", columnList = "id_grupo_tarea"),
        @Index(name = "idx_tareas_fase", columnList = "id_fase"),
        @Index(name = "idx_tareas_asignado", columnList = "id_usuario_asignado"),
        @Index(name = "idx_tareas_padre", columnList = "id_tarea_padre")
    }
)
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

    @Column(name = "descripcion", nullable = true, columnDefinition = "TEXT")
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridad", nullable = true, length = 20)
    private Prioridad prioridad;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_limite", nullable = true)
    private LocalDateTime fechaLimite;

    @UpdateTimestamp
    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @Column(name = "fecha_completada", nullable = true)
    private LocalDateTime fechaCompletada;

    @NotNull
    @Positive
    @Column(name = "orden", nullable = false)
    private Integer orden = 1;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "id_usuario_asignado", nullable = true)
    @ToString.Exclude
    private Usuario usuarioAsignado;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_grupo_tarea", nullable = false)
    @ToString.Exclude
    private GrupoTarea grupoTarea;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fase", nullable = false)
    @ToString.Exclude
    private Fase fase;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "id_tarea_padre", nullable = true)
    @ToString.Exclude
    private Tarea tareaPadre;

    // Relación reflexiva 1:N "Contiene"
    @OneToMany(
        mappedBy = "tareaPadre",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Tarea> subtareas = new ArrayList<>();

    // Relación 1:N "Tiene"
    @OneToMany(
        mappedBy = "tarea",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Comentario> comentarios = new ArrayList<>();

    // Relación 1:N "Etiqueta"
    @OneToMany(
        mappedBy = "tareaEtiquetada",
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Mensaje> mensajes = new ArrayList<>();
}