package com.sprintbuilder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sprintbuilder.domain.UsuarioEquipo;
import com.sprintbuilder.domain.enums.RolEquipo;

@Repository
public interface UsuarioEquipoRepository extends JpaRepository<UsuarioEquipo, Long> {

    // Busca todas las asignaciones de equipos asociadas a un usuario concreto
    List<UsuarioEquipo> findByUsuarioId(Long idUsuario);

    // Busca todas las asignaciones de miembros pertenecientes a un equipo concreto
    List<UsuarioEquipo> findByEquipoId(Long idEquipo);

    // Busca los miembros de un equipo que desempeñan un rol específico (COLABORADOR, GESTOR, DESARROLLADOR, ANALISTA)
    List<UsuarioEquipo> findByEquipoIdAndRol(Long idEquipo, RolEquipo rol);

    // Busca el registro de pertenencia exacto entre un usuario y un equipo
    Optional<UsuarioEquipo> findByUsuarioIdAndEquipoId(Long idUsuario, Long idEquipo);

    // Comprueba si un usuario ya pertenece a un equipo (evita duplicar la clave única usuario-equipo)
    boolean existsByUsuarioIdAndEquipoId(Long idUsuario, Long idEquipo);

    // Comprueba si existe otro registro distinto al ID indicado con la misma combinación usuario-equipo (validación en edición)
    boolean existsByUsuarioIdAndEquipoIdAndIdNot(Long idUsuario, Long idEquipo, Long id);

    // Cuenta el número total de miembros que integran un equipo
    long countByEquipoId(Long idEquipo);

    // Cuenta cuántos miembros de un equipo tienen asignado un rol determinado
    long countByEquipoIdAndRol(Long idEquipo, RolEquipo rol);

    // Busca y elimina la pertenencia de un usuario a un equipo a partir de ambos identificadores
    void deleteByUsuarioIdAndEquipoId(Long idUsuario, Long idEquipo);

    // Busca los miembros de un equipo cargando en la misma consulta los datos de cada Usuario (evita N+1)
    @Query("SELECT ue FROM UsuarioEquipo ue JOIN FETCH ue.usuario WHERE ue.equipo.id = :idEquipo")
    List<UsuarioEquipo> findByEquipoIdWithUsuario(@Param("idEquipo") Long idEquipo);

    // Busca las pertenencias de un usuario cargando en la misma consulta los datos de cada Equipo (evita N+1)
    @Query("SELECT ue FROM UsuarioEquipo ue JOIN FETCH ue.equipo WHERE ue.usuario.id = :idUsuario")
    List<UsuarioEquipo> findByUsuarioIdWithEquipo(@Param("idUsuario") Long idUsuario);
}