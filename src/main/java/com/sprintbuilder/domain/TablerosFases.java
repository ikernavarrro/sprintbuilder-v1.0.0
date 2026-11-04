package com.sprintbuilder.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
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
    private Long id; // Id Intermedio para TablerosFases
	
	@NotNull
    @Column(name = "id_tablero", nullable = false, updatable = false)
    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Tablero tablero; /*NOT NULL, PRIMARY KEY compuesta (pk_tableros_fases),
	 FOREIGN KEY (fk_tf_tablero) REFERENCES tableros(id_tablero) ON DELETE CASCADE ON UPDATE CASCADE*/
	
	@NotNull
    @Column(name = "id_fase", nullable = false, updatable = false)
    @EqualsAndHashCode.Include
	private Fases fase;/*NOT NULL, PRIMARY KEY compuesta (pk_tableros_fases), 
	FOREIGN KEY (fk_tf_fase) REFERENCES fases(id_fase) ON DELETE RESTRICT ON UPDATE CASCADE*/
	
	@PositiveOrZero
	@Column(name = "limite_wip", nullable = true, updatable = true)
	private Integer limiteWip; /*NULL, CHECK (limite_wip IS NULL OR limite_wip > 0) [ck_tf_limite_wip]*/
	
	@NotNull
	@Positive
	@Column(name = "orden", nullable = false, updatable = false)
	private int orden; /* NOT NULL, DEFAULT 1, CHECK(orden > 0) (ck_tf_orden_positivo) 
	UNIQUE COMPUESTO (uq_tableros_fases_orden)*/
}
