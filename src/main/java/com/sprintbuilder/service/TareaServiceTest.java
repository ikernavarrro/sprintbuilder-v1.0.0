package com.sprintbuilder.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.dto.EquipoRequestDTO;
import com.sprintbuilder.dto.EquipoResponseDTO;
import com.sprintbuilder.dto.GrupoTareaRequestDTO;
import com.sprintbuilder.dto.GrupoTareaResponseDTO;
import com.sprintbuilder.dto.TableroGrupoRequestDTO;
import com.sprintbuilder.dto.TableroRequestDTO;
import com.sprintbuilder.dto.TableroResponseDTO;
import com.sprintbuilder.dto.TablerosFasesResponseDTO;
import com.sprintbuilder.dto.TareaRequestDTO;
import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.repository.FaseRepository;

@SpringBootTest
@Transactional
class TareaServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private TableroService tableroService;

    @Autowired
    private GrupoTareaService grupoTareaService;

    @Autowired
    private TableroGrupoService tableroGrupoService;

    @Autowired
    private TablerosFasesService tablerosFasesService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private FaseRepository faseRepository;

    @Test
    void moverTarea_respetaLimiteWipYCompletaAutomaticamenteEnFinalizado() {
        UsuarioResponseDTO gestor = usuarioService.crear(new UsuarioRequestDTO(
            "gestor.wip@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Gestor", "Wip", RolSistema.USUARIO, null
        ));
        EquipoResponseDTO equipo = equipoService.crear(new EquipoRequestDTO(
            "Equipo WIP", null, EstadoEquipo.ACTIVO, gestor.id()
        ));
        TableroResponseDTO tablero = tableroService.crearConPlantilla(new TableroRequestDTO(
            "Tablero WIP", "Pruebas WIP", LocalDate.now(), LocalDate.now().plusDays(10), EstadoTablero.ACTIVO, equipo.id()
        ), gestor.id());
        GrupoTareaResponseDTO grupo = grupoTareaService.crear(new GrupoTareaRequestDTO("Grupo 1", null));
        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(tablero.id(), grupo.id(), 1));

        Fase pendiente = faseRepository.findByNombreIgnoreCase("Pendiente").orElseThrow();
        Fase enProceso = faseRepository.findByNombreIgnoreCase("En Proceso").orElseThrow();
        Fase finalizado = faseRepository.findByNombreIgnoreCase("Finalizado").orElseThrow();

        // Límite WIP = 1 en "En Proceso"
        TablerosFasesResponseDTO colProceso = tablerosFasesService.listarPorTablero(tablero.id()).stream()
            .filter(tf -> tf.idFase().equals(enProceso.getId()))
            .findFirst()
            .orElseThrow();
        tablerosFasesService.actualizarLimiteWip(colProceso.id(), 1);

        TareaResponseDTO t1 = tareaService.crear(new TareaRequestDTO(
            "Tarea 1", null, Prioridad.ALTA, null, 1, grupo.id(), enProceso.getId(), gestor.id(), null
        ));
        TareaResponseDTO t2 = tareaService.crear(new TareaRequestDTO(
            "Tarea 2", null, Prioridad.MEDIA, null, 1, grupo.id(), pendiente.getId(), gestor.id(), null
        ));

        // Intentar mover t2 a "En Proceso" debe fallar por superar el límite WIP (1/1)
        assertThrows(ReglaNegocioException.class, () ->
            tareaService.moverAFase(t2.id(), enProceso.getId(), 1)
        );

        // Mover t1 a "Finalizado" autocompleta fechaCompletada
        TareaResponseDTO completada = tareaService.moverAFase(t1.id(), finalizado.getId(), 1);
        assertNotNull(completada.fechaCompletada());

        // Sacarla de "Finalizado" limpia fechaCompletada
        TareaResponseDTO reabierta = tareaService.moverAFase(t1.id(), pendiente.getId(), 2);
        assertNull(reabierta.fechaCompletada());
    }

    @Test
    void actualizarTarea_impideCicloEnSubtareasYBloqueaTableroCerrado() {
        UsuarioResponseDTO gestor = usuarioService.crear(new UsuarioRequestDTO(
            "gestor.ciclo@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Gestor", "Ciclo", RolSistema.USUARIO, null
        ));
        EquipoResponseDTO equipo = equipoService.crear(new EquipoRequestDTO(
            "Equipo Ciclo", null, EstadoEquipo.ACTIVO, gestor.id()
        ));
        TableroResponseDTO tablero = tableroService.crearConPlantilla(new TableroRequestDTO(
            "Tablero Ciclo", null, LocalDate.now(), LocalDate.now().plusDays(7), EstadoTablero.ACTIVO, equipo.id()
        ), gestor.id());
        GrupoTareaResponseDTO grupo = grupoTareaService.crear(new GrupoTareaRequestDTO("Grupo Ciclo", null));
        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(tablero.id(), grupo.id(), 1));

        Fase pendiente = faseRepository.findByNombreIgnoreCase("Pendiente").orElseThrow();

        TareaResponseDTO padre = tareaService.crear(new TareaRequestDTO(
            "Tarea A", null, Prioridad.MEDIA, null, 1, grupo.id(), pendiente.getId(), gestor.id(), null
        ));
        TareaResponseDTO hija = tareaService.crear(new TareaRequestDTO(
            "Tarea B", null, Prioridad.MEDIA, null, 2, grupo.id(), pendiente.getId(), gestor.id(), padre.id()
        ));

        // Hacer que A dependa de B crea un ciclo A -> B -> A y debe lanzarse ReglaNegocioException
        assertThrows(ReglaNegocioException.class, () ->
            tareaService.actualizar(padre.id(), new TareaRequestDTO(
                "Tarea A", null, Prioridad.MEDIA, null, 1, grupo.id(), pendiente.getId(), gestor.id(), hija.id()
            ))
        );

        // Cerrar tablero y comprobar modo solo lectura
        tableroService.cerrarTablero(tablero.id(), gestor.id());
        assertThrows(ReglaNegocioException.class, () ->
            tareaService.completarTarea(padre.id())
        );
    }
}
