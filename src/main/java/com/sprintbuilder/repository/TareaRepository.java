package com.sprintbuilder.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sprintbuilder.domain.Tarea;
import com.sprintbuilder.domain.enums.Prioridad;

@Repository
public interface TareaRepository extends JpaRepository<Tarea, Long> {

    // Busca todas las tareas pertenecientes a un grupo de tareas ordenadas por su posición (orden ascendente)
    List<Tarea> findByGrupoTareaIdOrderByOrdenAsc(Long idGrupoTarea);

    // Busca todas las tareas que se encuentran en una fase específica ordenadas por su posición (orden ascendente)
    List<Tarea> findByFaseIdOrderByOrdenAsc(Long idFase);

    // Busca las tareas ubicadas en una celda concreta (intersección de grupo de tareas y fase) ordenadas por orden ascendente
    List<Tarea> findByGrupoTareaIdAndFaseIdOrderByOrdenAsc(Long idGrupoTarea, Long idFase);

    // Busca todas las tareas asignadas a un usuario concreto ordenadas por su fecha límite más próxima
    List<Tarea> findByUsuarioAsignadoIdOrderByFechaLimiteAsc(Long idUsuarioAsignado);

    // Busca todas las subtareas directas de una tarea padre ordenadas por orden ascendente
    List<Tarea> findByTareaPadreIdOrderByOrdenAsc(Long idTareaPadre);

    // Busca únicamente las tareas principales (sin tarea padre) de un grupo de tareas ordenadas por orden ascendente
    List<Tarea> findByGrupoTareaIdAndTareaPadreIsNullOrderByOrdenAsc(Long idGrupoTarea);

    // Busca las tareas filtrando por su nivel de prioridad (BAJA, MEDIA, ALTA, URGENTE)
    List<Tarea> findByPrioridad(Prioridad prioridad);

    // Comprueba si existen tareas asociadas a una fase (protección frente a ON DELETE RESTRICT)
    boolean existsByFaseId(Long idFase);

    // Cuenta cuántas tareas existen dentro de un grupo de tareas y una fase determinados
    long countByGrupoTareaIdAndFaseId(Long idGrupoTarea, Long idFase);

    // Busca el valor máximo de orden dentro de un grupo y fase concretos (o devuelve 0 si está vacío) para posicionar nuevas tareas
    @Query("SELECT COALESCE(MAX(t.orden), 0) FROM Tarea t WHERE t.grupoTarea.id = :idGrupoTarea AND t.fase.id = :idFase")
    Integer findMaxOrdenByGrupoTareaIdAndFaseId(
        @Param("idGrupoTarea") Long idGrupoTarea,
        @Param("idFase") Long idFase
    );

    // Cuenta el total de tareas de un tablero que están en una fase específica para validar el límite WIP de la columna
    @Query("SELECT COUNT(DISTINCT t) FROM Tarea t JOIN t.grupoTarea g JOIN g.tableros tg WHERE tg.tablero.id = :idTablero AND t.fase.id = :idFase")
    long countByTableroIdAndFaseId(
        @Param("idTablero") Long idTablero,
        @Param("idFase") Long idFase
    );

    // Busca todas las tareas vinculadas a cualquiera de los grupos de un tablero ordenadas por orden ascendente
    @Query("SELECT DISTINCT t FROM Tarea t JOIN t.grupoTarea g JOIN g.tableros tg WHERE tg.tablero.id = :idTablero ORDER BY t.orden ASC")
    List<Tarea> findByTableroIdOrderByOrdenAsc(@Param("idTablero") Long idTablero);
}
