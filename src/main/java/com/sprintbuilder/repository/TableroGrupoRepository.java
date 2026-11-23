package com.sprintbuilder.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.sprintbuilder.domain.TableroGrupo;

@Repository
public interface TableroGrupoRepository extends JpaRepository<TableroGrupo, Long> {

    // Busca las relaciones tablero-grupo de un tablero ordenadas por su posición (orden ascendente)
    List<TableroGrupo> findByTableroIdOrderByOrdenAsc(Long idTablero);

    // Busca todas las relaciones en las que participa un grupo de tareas concreto
    List<TableroGrupo> findByGrupoTareaId(Long idGrupoTarea);

    // Busca la relación específica entre un tablero y un grupo de tareas
    Optional<TableroGrupo> findByTableroIdAndGrupoTareaId(Long idTablero, Long idGrupoTarea);

    // Comprueba si un grupo de tareas ya está vinculado a un tablero (restricción única tablero-grupo)
    boolean existsByTableroIdAndGrupoTareaId(Long idTablero, Long idGrupoTarea);

    // Comprueba si existe otro registro distinto al ID indicado con la misma combinación tablero-grupo (validación en edición)
    boolean existsByTableroIdAndGrupoTareaIdAndIdNot(Long idTablero, Long idGrupoTarea, Long id);

    // Comprueba si ya existe un grupo ocupando ese número de orden dentro del tablero (restricción única tablero-orden)
    boolean existsByTableroIdAndOrden(Long idTablero, Integer orden);

    // Comprueba si existe otro registro distinto al ID indicado que ya ocupe ese orden en el tablero (validación en edición)
    boolean existsByTableroIdAndOrdenAndIdNot(Long idTablero, Integer orden, Long id);

    // Busca y elimina la vinculación entre un tablero y un grupo de tareas a partir de ambos identificadores
    void deleteByTableroIdAndGrupoTareaId(Long idTablero, Long idGrupoTarea);

    // Busca el valor máximo de orden asignado en un tablero (o devuelve 0 si está vacío) para calcular la siguiente posición
    @Query("SELECT COALESCE(MAX(tg.orden), 0) FROM TableroGrupo tg WHERE tg.tablero.id = :idTablero")
    Integer findMaxOrdenByTableroId(@Param("idTablero") Long idTablero);

    // Busca las relaciones tablero-grupo de un tablero cargando el grupo de tareas en la misma consulta (evita N+1)
    @Query("SELECT tg FROM TableroGrupo tg JOIN FETCH tg.grupoTarea WHERE tg.tablero.id = :idTablero ORDER BY tg.orden ASC")
    List<TableroGrupo> findByTableroIdWithGrupoTareaOrderByOrdenAsc(@Param("idTablero") Long idTablero);
}