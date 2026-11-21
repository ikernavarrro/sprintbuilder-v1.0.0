package com.sprintbuilder.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.enums.TipoNotificacion;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    // Busca todas las notificaciones de un usuario ordenadas de la más reciente a la más antigua
    List<Notificacion> findByUsuarioIdOrderByFechaNotificacionDesc(Long idUsuario);

    // Busca las notificaciones de un usuario filtrando por su estado de lectura (leídas o no leídas) ordenadas por fecha descendente
    List<Notificacion> findByUsuarioIdAndLeidoOrderByFechaNotificacionDesc(Long idUsuario, Boolean leido);

    // Busca las notificaciones de un usuario filtrando por el tipo de notificación ordenadas por fecha descendente
    List<Notificacion> findByUsuarioIdAndTipoOrderByFechaNotificacionDesc(Long idUsuario, TipoNotificacion tipo);

    // Cuenta cuántas notificaciones sin leer (leido = false) tiene pendientes un usuario
    long countByUsuarioIdAndLeidoFalse(Long idUsuario);

    // Localiza todas las notificaciones no leídas de un usuario y las actualiza masivamente a leídas (leido = true)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Notificacion n SET n.leido = true WHERE n.usuario.id = :idUsuario AND n.leido = false")
    int marcarTodasComoLeidasPorUsuario(@Param("idUsuario") Long idUsuario);
}
