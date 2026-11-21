package com.sprintbuilder.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.sprintbuilder.domain.GrupoTarea;

@Repository
public interface GrupoTareaRepository extends JpaRepository<GrupoTarea, Long> {

    // Busca grupos de tareas cuyo nombre contenga el texto indicado, ignorando mayúsculas y minúsculas
    List<GrupoTarea> findByNombreContainingIgnoreCase(String nombre);

    // Busca todos los grupos de tareas ordenados por su última fecha de actualización descendente
    List<GrupoTarea> findAllByOrderByFechaActualizacionDesc();

    // Busca todos los grupos de tareas vinculados a un tablero ordenados por su posición (orden ascendente)
    @Query("SELECT tg.grupoTarea FROM TableroGrupo tg WHERE tg.tablero.id = :idTablero ORDER BY tg.orden ASC")
    List<GrupoTarea> findByTableroIdOrderByOrdenAsc(@Param("idTablero") Long idTablero);
}