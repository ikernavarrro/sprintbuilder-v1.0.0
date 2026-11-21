package com.sprintbuilder.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sprintbuilder.domain.Comentario;

@Repository
public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    // Busca todos los comentarios de una tarea en orden cronológico (del más antiguo al más reciente)
    List<Comentario> findByTareaIdOrderByFechaPublicacionAsc(Long idTarea);

    // Busca todos los comentarios publicados por un usuario ordenados del más reciente al más antiguo
    List<Comentario> findByUsuarioAutorIdOrderByFechaPublicacionDesc(Long idUsuarioAutor);

    // Comprueba si un usuario ha publicado algún comentario (protección frente a ON DELETE RESTRICT)
    boolean existsByUsuarioAutorId(Long idUsuarioAutor);

    // Cuenta el número total de comentarios asociados a una tarea
    long countByTareaId(Long idTarea);

    // Busca los comentarios de una tarea cargando los datos del usuario autor en la misma consulta (JOIN FETCH) en orden cronológico
    @Query("SELECT c FROM Comentario c JOIN FETCH c.usuarioAutor WHERE c.tarea.id = :idTarea ORDER BY c.fechaPublicacion ASC")
    List<Comentario> findByTareaIdWithUsuarioAutorOrderByFechaPublicacionAsc(@Param("idTarea") Long idTarea);
}