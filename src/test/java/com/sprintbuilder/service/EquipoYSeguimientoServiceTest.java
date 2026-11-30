package com.sprintbuilder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Fase;
import com.sprintbuilder.domain.enums.EstadoEquipo;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.domain.enums.Prioridad;
import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.ComentarioRequestDTO;
import com.sprintbuilder.dto.ComentarioResponseDTO;
import com.sprintbuilder.dto.EquipoRequestDTO;
import com.sprintbuilder.dto.EquipoResponseDTO;
import com.sprintbuilder.dto.GrupoTareaRequestDTO;
import com.sprintbuilder.dto.GrupoTareaResponseDTO;
import com.sprintbuilder.dto.MensajeRequestDTO;
import com.sprintbuilder.dto.MensajeResponseDTO;
import com.sprintbuilder.dto.TableroGrupoRequestDTO;
import com.sprintbuilder.dto.TableroRequestDTO;
import com.sprintbuilder.dto.TableroResponseDTO;
import com.sprintbuilder.dto.TareaRequestDTO;
import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.dto.UsuarioEquipoRequestDTO;
import com.sprintbuilder.dto.UsuarioEquipoResponseDTO;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.repository.FaseRepository;

@SpringBootTest
@Transactional
class EquipoYSeguimientoServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private UsuarioEquipoService usuarioEquipoService;

    @Autowired
    private TableroService tableroService;

    @Autowired
    private GrupoTareaService grupoTareaService;

    @Autowired
    private TableroGrupoService tableroGrupoService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private ComentarioService comentarioService;

    @Autowired
    private MensajeService mensajeService;

    @Autowired
    private NotificacionService notificacionService;

    @Autowired
    private FaseRepository faseRepository;

    @Test
    void crearEquipo_asignaCreadorComoGestorEImpideEliminarUltimoGestor() {
        UsuarioResponseDTO creador = usuarioService.crear(new UsuarioRequestDTO(
            "creador.eq@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Jon", "Etxebarria", RolSistema.USUARIO, null
        ));

        EquipoResponseDTO equipo = equipoService.crear(new EquipoRequestDTO(
            "Equipo Alpha", null, EstadoEquipo.ACTIVO, creador.id()
        ));

        UsuarioEquipoResponseDTO membresia = usuarioEquipoService.obtenerPorUsuarioYEquipo(creador.id(), equipo.id());
        assertEquals(RolEquipo.GESTOR, membresia.rol());

        // No se puede degradar ni eliminar al último GESTOR del equipo
        assertThrows(ReglaNegocioException.class, () ->
            usuarioEquipoService.cambiarRol(membresia.id(), RolEquipo.COLABORADOR, creador.id())
        );
        assertThrows(ReglaNegocioException.class, () ->
            usuarioEquipoService.eliminarMiembro(creador.id(), equipo.id(), creador.id())
        );
    }

    @Test
    void comentariosYChat_bloqueanUsuariosExternosAlEquipo() {
        UsuarioResponseDTO gestor = usuarioService.crear(new UsuarioRequestDTO(
            "gestor.seg@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Ane", "Mendieta", RolSistema.USUARIO, null
        ));
        UsuarioResponseDTO externo = usuarioService.crear(new UsuarioRequestDTO(
            "externo.seg@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Unai", "Salazar", RolSistema.USUARIO, null
        ));

        EquipoResponseDTO equipo = equipoService.crear(new EquipoRequestDTO(
            "Equipo Privado", null, EstadoEquipo.ACTIVO, gestor.id()
        ));
        TableroResponseDTO tablero = tableroService.crearConPlantilla(new TableroRequestDTO(
            "Tablero Privado", null, LocalDate.now(), LocalDate.now().plusDays(7), EstadoTablero.ACTIVO, equipo.id()
        ), gestor.id());
        GrupoTareaResponseDTO grupo = grupoTareaService.crear(new GrupoTareaRequestDTO("Sprint 1", null));
        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(tablero.id(), grupo.id(), 1));

        Fase pendiente = faseRepository.findByNombreIgnoreCase("Pendiente").orElseThrow();
        TareaResponseDTO tarea = tareaService.crear(new TareaRequestDTO(
            "Tarea Privada", null, Prioridad.MEDIA, null, 1, grupo.id(), pendiente.getId(), gestor.id(), null
        ));

        assertThrows(OperacionNoPermitidaException.class, () ->
            comentarioService.crear(new ComentarioRequestDTO("Intento externo", externo.id(), tarea.id()))
        );
        assertThrows(OperacionNoPermitidaException.class, () ->
            mensajeService.publicar(new MensajeRequestDTO("Mensaje externo", externo.id(), equipo.id(), null))
        );
    }

    @Test
    void publicarComentarioYMensajeConMencion_generaNotificacionesYEnriqueceNombres() {
        UsuarioResponseDTO gestor = usuarioService.crear(new UsuarioRequestDTO(
            "gestor.com@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Nerea", "Bilbao", RolSistema.USUARIO, null
        ));
        UsuarioResponseDTO dev = usuarioService.crear(new UsuarioRequestDTO(
            "dev.com@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Mikel", "Agirre", RolSistema.USUARIO, null
        ));

        EquipoResponseDTO equipo = equipoService.crear(new EquipoRequestDTO(
            "Equipo Seguimiento", null, EstadoEquipo.ACTIVO, gestor.id()
        ));
        usuarioEquipoService.agregarMiembro(
            new UsuarioEquipoRequestDTO(dev.id(), equipo.id(), RolEquipo.DESARROLLADOR), gestor.id()
        );

        TableroResponseDTO tablero = tableroService.crearConPlantilla(new TableroRequestDTO(
            "Tablero Seguimiento", null, LocalDate.now(), LocalDate.now().plusDays(14), EstadoTablero.ACTIVO, equipo.id()
        ), gestor.id());
        GrupoTareaResponseDTO grupo = grupoTareaService.crear(new GrupoTareaRequestDTO("Backlog", null));
        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(tablero.id(), grupo.id(), 1));

        Fase pendiente = faseRepository.findByNombreIgnoreCase("Pendiente").orElseThrow();
        TareaResponseDTO tarea = tareaService.crear(new TareaRequestDTO(
            "Implementar endpoint", null, Prioridad.ALTA, null, 1, grupo.id(), pendiente.getId(), dev.id(), null
        ));

        // Comentario con mención @Mikel
        ComentarioResponseDTO comentario = comentarioService.crear(new ComentarioRequestDTO(
            "Revisado @Mikel, puedes avanzar con las pruebas.", gestor.id(), tarea.id()
        ));
        assertEquals("Nerea Bilbao", comentario.nombreUsuarioAutor());

        // Mensaje en chat etiquetando la tarea
        MensajeResponseDTO mensaje = mensajeService.publicar(new MensajeRequestDTO(
            "Bloque resuelto en la tarea etiquetada.", gestor.id(), equipo.id(), tarea.id()
        ));
        assertEquals("Nerea Bilbao", mensaje.nombreUsuarioAutor());
        assertEquals("Implementar endpoint", mensaje.nombreTareaEtiquetada());
        assertNotNull(mensaje.fechaPublicacion());

        var mencionesDev = notificacionService.listarPorUsuarioYTipo(dev.id(), TipoNotificacion.MENCION);
        assertTrue(mencionesDev.size() >= 2);
    }
}