package com.sprintbuilder.domain;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(
    name = "fases",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_fases_nombre", columnNames = {"nombre"})
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class Fase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_fase", nullable = false, updatable = false)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank
    @Size(max = 80)
    @Column(name = "nombre", nullable = false, unique = true, length = 80)
    private String nombre;

    // Relación N:M "Tiene"
    @OneToMany(
        mappedBy = "fase",
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<TablerosFases> tableros = new ArrayList<>();

    // Relación 1:N "Se desarrolla"
    @OneToMany(
        mappedBy = "fase",
        fetch = FetchType.LAZY
    )
    @ToString.Exclude
    private List<Tarea> tareas = new ArrayList<>();
}