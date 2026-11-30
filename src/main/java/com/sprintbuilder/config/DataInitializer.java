package com.sprintbuilder.config;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Fase;
import com.sprintbuilder.domain.enums.EstadoEquipo;
import com.sprintbuilder.domain.enums.EstadoTablero;
import com.sprintbuilder.domain.enums.Prioridad;
import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolEquipo;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.dto.ComentarioRequestDTO;
import com.sprintbuilder.dto.EquipoRequestDTO;
import com.sprintbuilder.dto.EquipoResponseDTO;
import com.sprintbuilder.dto.GrupoTareaRequestDTO;
import com.sprintbuilder.dto.GrupoTareaResponseDTO;
import com.sprintbuilder.dto.MensajeRequestDTO;
import com.sprintbuilder.dto.TableroGrupoRequestDTO;
import com.sprintbuilder.dto.TableroRequestDTO;
import com.sprintbuilder.dto.TableroResponseDTO;
import com.sprintbuilder.dto.TablerosFasesResponseDTO;
import com.sprintbuilder.dto.TareaRequestDTO;
import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.dto.UsuarioEquipoRequestDTO;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.repository.FaseRepository;
import com.sprintbuilder.repository.UsuarioRepository;
import com.sprintbuilder.service.ComentarioService;
import com.sprintbuilder.service.EquipoService;
import com.sprintbuilder.service.GrupoTareaService;
import com.sprintbuilder.service.MensajeService;
import com.sprintbuilder.service.TableroGrupoService;
import com.sprintbuilder.service.TableroService;
import com.sprintbuilder.service.TablerosFasesService;
import com.sprintbuilder.service.TareaService;
import com.sprintbuilder.service.UsuarioEquipoService;
import com.sprintbuilder.service.UsuarioService;

@Component
@Profile("dev")
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final FaseRepository faseRepository;
    private final UsuarioService usuarioService;
    private final EquipoService equipoService;
    private final UsuarioEquipoService usuarioEquipoService;
    private final TableroService tableroService;
    private final GrupoTareaService grupoTareaService;
    private final TableroGrupoService tableroGrupoService;
    private final TablerosFasesService tablerosFasesService;
    private final TareaService tareaService;
    private final ComentarioService comentarioService;
    private final MensajeService mensajeService;

    public DataInitializer(
            UsuarioRepository usuarioRepository,
            FaseRepository faseRepository,
            UsuarioService usuarioService,
            EquipoService equipoService,
            UsuarioEquipoService usuarioEquipoService,
            TableroService tableroService,
            GrupoTareaService grupoTareaService,
            TableroGrupoService tableroGrupoService,
            TablerosFasesService tablerosFasesService,
            TareaService tareaService,
            ComentarioService comentarioService,
            MensajeService mensajeService) {
        this.usuarioRepository = usuarioRepository;
        this.faseRepository = faseRepository;
        this.usuarioService = usuarioService;
        this.equipoService = equipoService;
        this.usuarioEquipoService = usuarioEquipoService;
        this.tableroService = tableroService;
        this.grupoTareaService = grupoTareaService;
        this.tableroGrupoService = tableroGrupoService;
        this.tablerosFasesService = tablerosFasesService;
        this.tareaService = tareaService;
        this.comentarioService = comentarioService;
        this.mensajeService = mensajeService;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        // 1. Usuarios precargados (Admin, Profesor/Moderador solo lectura y Alumnos)
        usuarioService.crear(new UsuarioRequestDTO(
            "admin@sprintbuilder.com", null, "Admin1234!", Proveedor.LOCAL,
            "Admin", "Sistema", RolSistema.ADMIN, null
        ));

        usuarioService.crear(new UsuarioRequestDTO(
            "profesor@sprintbuilder.com", null, "Profe1234!", Proveedor.LOCAL,
            "Profesor", "Tutor DAW2", RolSistema.MODERADOR, null
        ));

        UsuarioResponseDTO iker = usuarioService.crear(new UsuarioRequestDTO(
            "iker@sprintbuilder.com", null, "Sprint1234!", Proveedor.LOCAL,
            "Iker", "Navarro", RolSistema.USUARIO, null
        ));
        UsuarioResponseDTO aitor = usuarioService.crear(new UsuarioRequestDTO(
            "aitor@sprintbuilder.com", null, "Sprint1234!", Proveedor.LOCAL,
            "Aitor", "Equipo", RolSistema.USUARIO, null
        ));
        UsuarioResponseDTO asier = usuarioService.crear(new UsuarioRequestDTO(
            "asier@sprintbuilder.com", null, "Sprint1234!", Proveedor.LOCAL,
            "Asier", "Equipo", RolSistema.USUARIO, null
        ));
        UsuarioResponseDTO diego = usuarioService.crear(new UsuarioRequestDTO(
            "diego@sprintbuilder.com", null, "Sprint1234!", Proveedor.LOCAL,
            "Diego", "Equipo", RolSistema.USUARIO, null
        ));

        // 2. Equipo inicial (Iker queda registrado automáticamente como GESTOR de su equipo)
        EquipoResponseDTO equipo = equipoService.crear(new EquipoRequestDTO(
            "Equipo 2 - SprintBuilder", null, EstadoEquipo.ACTIVO, iker.id()
        ));

        usuarioEquipoService.agregarMiembro(new UsuarioEquipoRequestDTO(aitor.id(), equipo.id(), RolEquipo.DESARROLLADOR), iker.id());
        usuarioEquipoService.agregarMiembro(new UsuarioEquipoRequestDTO(asier.id(), equipo.id(), RolEquipo.ANALISTA), iker.id());
        usuarioEquipoService.agregarMiembro(new UsuarioEquipoRequestDTO(diego.id(), equipo.id(), RolEquipo.COLABORADOR), iker.id());

        // 3. Tablero Kanban con plantilla (Pendiente, En Proceso, Bloqueado, Finalizado)
        TableroResponseDTO tablero = tableroService.crearConPlantilla(new TableroRequestDTO(
            "Reto 03 - MVP SprintBuilder",
            "Tablero principal para la gestión de tareas del reto DAW2.",
            LocalDate.now(),
            LocalDate.now().plusDays(21),
            EstadoTablero.ACTIVO,
            equipo.id()
        ), iker.id());

        Fase fasePendiente = faseRepository.findByNombreIgnoreCase("Pendiente").orElseThrow();
        Fase faseEnProceso = faseRepository.findByNombreIgnoreCase("En Proceso").orElseThrow();
        Fase faseBloqueado = faseRepository.findByNombreIgnoreCase("Bloqueado").orElseThrow();
        Fase faseFinalizado = faseRepository.findByNombreIgnoreCase("Finalizado").orElseThrow();

        // Configurar límite WIP = 3 en "En Proceso" para pruebas visuales y funcionales
        TablerosFasesResponseDTO columnaEnProceso = tablerosFasesService.listarPorTablero(tablero.id()).stream()
            .filter(tf -> tf.idFase().equals(faseEnProceso.getId()))
            .findFirst()
            .orElseThrow();
        tablerosFasesService.actualizarLimiteWip(columnaEnProceso.id(), 3);

        // 4. Grupos de tareas asociados al tablero
        GrupoTareaResponseDTO grupoBackend = grupoTareaService.crear(new GrupoTareaRequestDTO(
            "Backend y Seguridad", "Servicios, autenticación y pruebas automatizadas"
        ));
        GrupoTareaResponseDTO grupoFrontend = grupoTareaService.crear(new GrupoTareaRequestDTO(
            "Vistas Kanban y UX", "Plantillas Thymeleaf, Bootstrap y Drag & Drop"
        ));

        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(tablero.id(), grupoBackend.id(), 1));
        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(tablero.id(), grupoFrontend.id(), 2));

        // 5. Tareas y subtarea de ejemplo con responsables individuales
        TareaResponseDTO tareaApi = tareaService.crear(new TareaRequestDTO(
            "Validar seguridad y permisos por equipo",
            "Comprobar @PreAuthorize y bloqueo de accesos no autorizados.",
            Prioridad.URGENTE,
            LocalDateTime.now().plusDays(3),
            1,
            grupoBackend.id(),
            faseEnProceso.getId(),
            iker.id(),
            null
        ));

        tareaService.crear(new TareaRequestDTO(
            "Añadir tests JUnit de límite WIP",
            "Cubrir creación y movimiento de tareas respetando el límite WIP.",
            Prioridad.MEDIA,
            LocalDateTime.now().plusDays(4),
            2,
            grupoBackend.id(),
            faseEnProceso.getId(),
            asier.id(),
            tareaApi.id()
        ));

        tareaService.crear(new TareaRequestDTO(
            "Maquetar vista Kanban con Bootstrap",
            "Diseñar columnas, tarjetas y cambio de estado con JS vanilla.",
            Prioridad.ALTA,
            LocalDateTime.now().plusDays(7),
            1,
            grupoFrontend.id(),
            fasePendiente.getId(),
            aitor.id(),
            null
        ));

        tareaService.crear(new TareaRequestDTO(
            "Revisar integración Docker MySQL",
            "A la espera de validar credenciales de entorno con el equipo.",
            Prioridad.ALTA,
            LocalDateTime.now().plusDays(5),
            1,
            grupoFrontend.id(),
            faseBloqueado.getId(),
            diego.id(),
            null
        ));

        tareaService.crear(new TareaRequestDTO(
            "Configurar Google OAuth2",
            "Login híbrido LOCAL + GOOGLE + AMBOS probado en local.",
            Prioridad.BAJA,
            LocalDateTime.now().plusDays(1),
            1,
            grupoBackend.id(),
            faseFinalizado.getId(),
            iker.id(),
            null
        ));

        // 6. Seguimiento inicial (comentario y mensaje en chat)
        comentarioService.crear(new ComentarioRequestDTO(
            "Revisado el flujo de permisos con @Iker, listo para probar en JUnit.",
            aitor.id(),
            tareaApi.id()
        ));

        mensajeService.publicar(new MensajeRequestDTO(
            "Arrancamos la recta final del MVP. @Diego revisa la tarea bloqueada cuando puedas.",
            iker.id(),
            equipo.id(),
            tareaApi.id()
        ));
    }
}