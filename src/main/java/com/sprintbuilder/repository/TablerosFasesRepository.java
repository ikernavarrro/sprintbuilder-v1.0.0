package com.sprintbuilder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sprintbuilder.domain.TablerosFases;

@Repository
public interface TablerosFasesRepository extends JpaRepository<TablerosFases, Long> {

    // Busca las relaciones tablero-fase de un tablero ordenadas por su posición de columna (orden ascendente)
    List<TablerosFases> findByTableroIdOrderByOrdenAsc(Long idTablero);

    // Busca todas las asignaciones en las que participa una fase concreta
    List<TablerosFases> findByFaseId(Long idFase);

    // Busca la configuración específica (orden y límite WIP) de una fase dentro de un tablero
    Optional<TablerosFases> findByTableroIdAndFaseId(Long idTablero, Long idFase);

    // Comprueba si una fase ya está añadida a un tablero (restricción única tablero-fase)
    boolean existsByTableroIdAndFaseId(Long idTablero, Long idFase);

    // Comprueba si otro registro distinto al ID indicado ya asocia ese par tablero-fase (validación en edición)
    boolean existsByTableroIdAndFaseIdAndIdNot(Long idTablero, Long idFase, Long id);

    // Comprueba si ya hay una fase ocupando esa posición de orden en el tablero (restricción única tablero-orden)
    boolean existsByTableroIdAndOrden(Long idTablero, Integer orden);

    // Comprueba si otro registro distinto al ID indicado ya ocupa ese orden en el tablero (validación en edición)
    boolean existsByTableroIdAndOrdenAndIdNot(Long idTablero, Integer orden, Long id);

    // Comprueba si una fase está siendo utilizada en algún tablero (protección frente a ON DELETE RESTRICT)
    boolean existsByFaseId(Long idFase);

    // Busca y elimina la vinculación entre un tablero y una fase a partir de ambos identificadores
    void deleteByTableroIdAndFaseId(Long idTablero, Long idFase);

    // Busca el valor máximo de orden de las fases de un tablero (o devuelve 0 si está vacío) para calcular la siguiente columna
    @Query("SELECT COALESCE(MAX(tf.orden), 0) FROM TablerosFases tf WHERE tf.tablero.id = :idTablero")
    Integer findMaxOrdenByTableroId(@Param("idTablero") Long idTablero);

    // Busca las configuraciones de fase de un tablero cargando cada Fase en la misma consulta (JOIN FETCH) ordenadas por orden ascendente
    @Query("SELECT tf FROM TablerosFases tf JOIN FETCH tf.fase WHERE tf.tablero.id = :idTablero ORDER BY tf.orden ASC")
    List<TablerosFases> findByTableroIdWithFaseOrderByOrdenAsc(@Param("idTablero") Long idTablero);
}