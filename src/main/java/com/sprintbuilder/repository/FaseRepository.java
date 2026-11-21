package com.sprintbuilder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sprintbuilder.domain.Fase;

@Repository
public interface FaseRepository extends JpaRepository<Fase, Long> {

    // Busca una fase por su nombre exacto
    Optional<Fase> findByNombre(String nombre);

    // Busca una fase por su nombre ignorando mayúsculas y minúsculas
    Optional<Fase> findByNombreIgnoreCase(String nombre);

    // Comprueba si ya existe una fase con ese nombre exacto
    boolean existsByNombre(String nombre);

    // Comprueba si ya existe una fase con ese nombre sin distinguir mayúsculas o minúsculas
    boolean existsByNombreIgnoreCase(String nombre);

    // Comprueba si otra fase distinta al ID indicado ya utiliza ese nombre (validación en edición)
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    // Busca las fases configuradas en un tablero ordenadas por su posición de columna (orden ascendente)
    @Query("SELECT tf.fase FROM TablerosFases tf WHERE tf.tablero.id = :idTablero ORDER BY tf.orden ASC")
    List<Fase> findByTableroIdOrderByOrdenAsc(@Param("idTablero") Long idTablero);
}
