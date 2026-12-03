package com.sprintbuilder.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.sprintbuilder.domain.Equipo;
import com.sprintbuilder.domain.enums.EstadoEquipo;

@Repository
public interface EquipoRepository extends JpaRepository<Equipo, Long> {
// Busca todos los equipos creados por un usuario específico
	List<Equipo> findByUsuarioCreadorId(Long idUsuarioCreador);

// Comprueba si un usuario es creador de algún equipo (protección frente a ON DELETE RESTRICT)
	boolean existsByUsuarioCreadorId(Long idUsuarioCreador);

// Busca los equipos que se encuentran en un estado determinado (ACTIVO, INACTIVO, ARCHIVADO)
	List<Equipo> findByEstado(EstadoEquipo estado);

// Busca equipos cuyo nombre contenga la cadena indicada, ignorando mayúsculas y minúsculas
	List<Equipo> findByNombreContainingIgnoreCase(String nombre);

// Busca todos los equipos a los que pertenece un usuario como miembro (a través de UsuarioEquipo)
	@Query("SELECT DISTINCT e FROM Equipo e JOIN e.usuarios ue WHERE ue.usuario.id= :idUsuario")
	List<Equipo> findEquiposByUsuarioMiembroId(@Param("idUsuario") Long idUsuario);

// Busca los equipos a los que pertenece un usuario como miembro filtrando además por el estado del equipo
	@Query("SELECT DISTINCT e FROM Equipo e JOIN e.usuarios ue WHERE ue.usuario.id= :idUsuario AND e.estado = :estado")
	List<Equipo> findEquiposByUsuarioMiembroIdAndEstado(@Param("idUsuario") Long idUsuario,
			@Param("estado") EstadoEquipo estado);
}