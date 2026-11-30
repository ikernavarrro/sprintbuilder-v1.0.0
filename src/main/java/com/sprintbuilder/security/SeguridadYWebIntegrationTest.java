package com.sprintbuilder.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.sprintbuilder.domain.Fase;
import com.sprintbuilder.domain.Usuario;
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
import com.sprintbuilder.dto.TareaRequestDTO;
import com.sprintbuilder.dto.TareaResponseDTO;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.repository.FaseRepository;
import com.sprintbuilder.repository.UsuarioRepository;
import com.sprintbuilder.service.EquipoService;
import com.sprintbuilder.service.GrupoTareaService;
import com.sprintbuilder.service.TableroGrupoService;
import com.sprintbuilder.service.TableroService;
import com.sprintbuilder.service.TareaService;
import com.sprintbuilder.service.UsuarioService;

@SpringBootTest
@Transactional
class SeguridadYWebIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private TableroService tableroService;

    @Autowired
    private GrupoTareaService grupoTareaService;

    @Autowired
    private TableroGrupoService tableroGrupoService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private FaseRepository faseRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .build();
    }

    @Test
    void healthEndpoint_esPublicoYDevuelveUp() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.application").value("SprintBuilder"));
    }

    @Test
    void rutaProtegidaSinAutenticacion_redirigeALogin() throws Exception {
        mockMvc.perform(get("/equipos"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void rutaSoloAdmin_bloqueaUsuarioNormalYPermiteAdmin() throws Exception {
        UsuarioResponseDTO adminDto = usuarioService.crear(new UsuarioRequestDTO(
            "admin.sec@test.com", null, "Admin1234!", Proveedor.LOCAL,
            "Admin", "Sec", RolSistema.ADMIN, null
        ));
        UsuarioResponseDTO normalDto = usuarioService.crear(new UsuarioRequestDTO(
            "user.sec@test.com", null, "Sprint1234!", Proveedor.LOCAL,
            "User", "Sec", RolSistema.USUARIO, null
        ));
        usuarioService.desactivar(normalDto.id(), adminDto.id());

        Usuario adminEntity = usuarioRepository.findById(adminDto.id()).orElseThrow();
        Usuario normalEntity = usuarioRepository.findById(normalDto.id()).orElseThrow();

        // Usuario normal no puede acceder a /usuarios ni reactivar cuentas
        mockMvc.perform(get("/usuarios").with(user(new SprintBuilderUserDetails(normalEntity))))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/usuarios/" + normalDto.id() + "/reactivar")
                .with(user(new SprintBuilderUserDetails(normalEntity)))
                .with(csrf()))
            .andExpect(status().isForbidden());

        // ADMIN sí puede reactivar cuentas
        mockMvc.perform(post("/usuarios/" + normalDto.id() + "/reactivar")
                .with(user(new SprintBuilderUserDetails(adminEntity)))
                .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/usuarios"));
    }

    @Test
    void apiMoverTareaKanban_bloqueaExternoYPermiteMiembro() throws Exception {
        UsuarioResponseDTO miembroDto = usuarioService.crear(new UsuarioRequestDTO(
            "miembro.api@test.com", null, "Sprint1234!", Proveedor.LOCAL,
            "Miembro", "Api", RolSistema.USUARIO, null
        ));
        UsuarioResponseDTO externoDto = usuarioService.crear(new UsuarioRequestDTO(
            "externo.api@test.com", null, "Sprint1234!", Proveedor.LOCAL,
            "Externo", "Api", RolSistema.USUARIO, null
        ));

        EquipoResponseDTO equipo = equipoService.crear(new EquipoRequestDTO(
            "Equipo API", null, EstadoEquipo.ACTIVO, miembroDto.id()
        ));
        TableroResponseDTO tablero = tableroService.crearConPlantilla(new TableroRequestDTO(
            "Tablero API", null, LocalDate.now(), LocalDate.now().plusDays(5), EstadoTablero.ACTIVO, equipo.id()
        ), miembroDto.id());
        GrupoTareaResponseDTO grupo = grupoTareaService.crear(new GrupoTareaRequestDTO("Grupo API", null));
        tableroGrupoService.asociarGrupoATablero(new TableroGrupoRequestDTO(tablero.id(), grupo.id(), 1));

        Fase pendiente = faseRepository.findByNombreIgnoreCase("Pendiente").orElseThrow();
        Fase enProceso = faseRepository.findByNombreIgnoreCase("En Proceso").orElseThrow();

        TareaResponseDTO tarea = tareaService.crear(new TareaRequestDTO(
            "Tarea API", null, Prioridad.MEDIA, null, 1, grupo.id(), pendiente.getId(), miembroDto.id(), null
        ));

        Usuario miembroEntity = usuarioRepository.findById(miembroDto.id()).orElseThrow();
        Usuario externoEntity = usuarioRepository.findById(externoDto.id()).orElseThrow();

        // Usuario externo al equipo recibe 403 Forbidden
        mockMvc.perform(patch("/api/tareas/" + tarea.id() + "/fase")
                .param("idNuevaFase", enProceso.getId().toString())
                .with(user(new SprintBuilderUserDetails(externoEntity)))
                .with(csrf()))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error").exists());

        // Miembro del equipo mueve la tarea correctamente (200 OK)
        mockMvc.perform(patch("/api/tareas/" + tarea.id() + "/fase")
                .param("idNuevaFase", enProceso.getId().toString())
                .with(user(new SprintBuilderUserDetails(miembroEntity)))
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.idFase").value(enProceso.getId()));
    }
}