package com.sprintbuilder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.exception.RecursoDuplicadoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.repository.UsuarioRepository;

@SpringBootTest
@Transactional
class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private NotificacionService notificacionService;

    @Test
    void crearUsuarioLocal_cifraPasswordYGeneraNotificacionBienvenida() {
        UsuarioResponseDTO creado = usuarioService.crear(new UsuarioRequestDTO(
            "nuevo.local@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Lucia", "Perez", RolSistema.USUARIO, null
        ));

        Usuario entidad = usuarioRepository.findById(creado.id()).orElseThrow();
        assertNotNull(entidad.getHash());
        assertNotEquals("ClaveSegura123", entidad.getHash());
        assertTrue(entidad.getHash().startsWith("$2"));
        assertEquals(1L, notificacionService.contarNoLeidas(creado.id()));
    }

    @Test
    void crearUsuarioConEmailDuplicado_lanzaExcepcionConflicto() {
        UsuarioRequestDTO dto = new UsuarioRequestDTO(
            "duplicado@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Mario", "Lopez", RolSistema.USUARIO, null
        );
        usuarioService.crear(dto);

        assertThrows(RecursoDuplicadoException.class, () -> usuarioService.crear(dto));
    }

    @Test
    void loginGoogleSobreCuentaLocalExistente_vinculaAutomaticamenteAAmbos() {
        UsuarioResponseDTO local = usuarioService.crear(new UsuarioRequestDTO(
            "hibrido@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Elena", "Ruiz", RolSistema.USUARIO, null
        ));

        UsuarioResponseDTO vinculado = usuarioService.procesarLoginOAuth2Google(
            "hibrido@test.com", "google-sub-999", "Elena", "Ruiz", "https://avatar.test/elena.png"
        );

        assertEquals(local.id(), vinculado.id());
        assertEquals(Proveedor.AMBOS, vinculado.proveedor());
        assertEquals("google-sub-999", vinculado.googleId());
        assertNotNull(vinculado.ultimoAcceso());
    }

    @Test
    void usuarioDesactivado_noPuedeIniciarSesionConGoogle() {
        UsuarioResponseDTO creado = usuarioService.crear(new UsuarioRequestDTO(
            "inactivo@test.com", null, "ClaveSegura123", Proveedor.LOCAL,
            "Carlos", "Gomez", RolSistema.USUARIO, null
        ));
        usuarioService.desactivar(creado.id(), creado.id());

        assertThrows(ReglaNegocioException.class, () ->
            usuarioService.procesarLoginOAuth2Google("inactivo@test.com", "google-sub-000", "Carlos", "Gomez", null)
        );
    }
}