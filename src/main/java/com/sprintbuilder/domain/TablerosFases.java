package com.sprintbuilder.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(
    name = "tableros_fases",
    uniqueConstraints = {
        @UniqueConstraint(name = "pk_tableros_fases", columnNames = {"id_tablero", "id_fase"}),
        @UniqueConstraint(name = "uq_tableros_fases_orden", columnNames = {"id_tablero", "orden"})
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class TablerosFases {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tablero_fase", nullable = false, updatable = false)
    @EqualsAndHashCode.Include
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tablero", nullable = false)
    @ToString.Exclude
    private Tablero tablero;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fase", nullable = false)
    @ToString.Exclude
    private Fase fase;

    @Positive
    @Column(name = "limite_wip", nullable = true)
    private Integer limiteWip;

    @NotNull
    @Positive
    @Column(name = "orden", nullable = false)
    private Integer orden = 1;
}