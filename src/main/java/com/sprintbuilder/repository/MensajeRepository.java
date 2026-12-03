package com.sprintbuilder.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sprintbuilder.domain.Mensaje;

@Repository
public interface MensajeRepository extends JpaRepository<Mensaje, Long> {

    // Busca los mensajes del chat de un equipo ordenados del más reciente al más antiguo
    List<Mensaje> findByEquipoIdOrderByFechaPublicacionDesc(Long idEquipo);

    // Busca los mensajes del chat de un equipo en orden cronológico (del más antiguo al más reciente)
    List<Mensaje> findByEquipoIdOrderByFechaPublicacionAsc(Long idEquipo);

    // Busca todos los mensajes enviados por un usuario concreto ordenados por fecha descendente
    List<Mensaje> findByUsuarioAutorIdOrderByFechaPublicacionDesc(Long idUsuarioAutor);

    // Busca los mensajes en los que se ha etiquetado una tarea específica ordenados por fecha descendente
    List<Mensaje> findByTareaEtiquetadaIdOrderByFechaPublicacionDesc(Long idTareaEtiquetada);

    // Comprueba si un usuario ha enviado algún mensaje en el chat (protección frente a ON DELETE RESTRICT)
    boolean existsByUsuarioAutorId(Long idUsuarioAutor);

    // Cuenta el número total de mensajes publicados en un equipo
    long countByEquipoId(Long idEquipo);

    // Busca los mensajes de un equipo cargando autor y tarea etiquetada en una sola consulta (JOIN FETCH / LEFT JOIN FETCH)
    @Query("SELECT m FROM Mensaje m JOIN FETCH m.usuarioAutor LEFT JOIN FETCH m.tareaEtiquetada WHERE m.equipo.id = :idEquipo ORDER BY m.fechaPublicacion DESC")
    List<Mensaje> findByEquipoIdWithDetailsOrderByFechaPublicacionDesc(@Param("idEquipo") Long idEquipo);

    // Desvincula una tarea etiquetada de los mensajes antes de eliminarla
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Mensaje m SET m.tareaEtiquetada = null WHERE m.tareaEtiquetada.id = :idTarea")
    int desvincularTarea(@Param("idTarea") Long idTarea);
}