package com.sprintbuilder.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.sprintbuilder.domain.Tablero;
import com.sprintbuilder.domain.enums.EstadoTablero;

@Repository
public interface TableroRepository extends JpaRepository<Tablero, Long> {

    // Busca todos los tableros que pertenecen a un equipo concreto
    List<Tablero> findByEquipoId(Long idEquipo);

    // Busca los tableros de un equipo ordenados por su última actualización de más reciente a más antigua
    List<Tablero> findByEquipoIdOrderByFechaActualizacionDesc(Long idEquipo);

    // Busca los tableros de un equipo filtrando por su estado (ACTIVO, CERRADO)
    List<Tablero> findByEquipoIdAndEstado(Long idEquipo, EstadoTablero estado);

    // Busca todos los tableros del sistema que tienen un estado concreto
    List<Tablero> findByEstado(EstadoTablero estado);

    // Busca tableros cuyo título contenga el texto indicado, ignorando mayúsculas y minúsculas
    List<Tablero> findByTituloContainingIgnoreCase(String titulo);

    // Cuenta el número total de tableros asociados a un equipo
    long countByEquipoId(Long idEquipo);
}