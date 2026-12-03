package com.sprintbuilder.security;

import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.repository.UsuarioRepository;
import com.sprintbuilder.service.UsuarioService;

@Service
public class CustomOidcUserService extends OidcUserService {

    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;

    public CustomOidcUserService(
            UsuarioService usuarioService,
            UsuarioRepository usuarioRepository) {
        this.usuarioService = usuarioService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);

        String email = oidcUser.getEmail();
        String googleId = oidcUser.getSubject();
        String nombre = oidcUser.getGivenName() != null ? oidcUser.getGivenName() : oidcUser.getFullName();
        String apellidos = oidcUser.getFamilyName();
        String avatarUrl = oidcUser.getPicture();

        UsuarioResponseDTO respuesta = usuarioService.procesarLoginOAuth2Google(
            email,
            googleId,
            nombre,
            apellidos,
            avatarUrl
        );

        Usuario usuarioPersistido = usuarioRepository.findById(respuesta.id())
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado tras autenticación con Google."));

        return new SprintBuilderUserDetails(
            usuarioPersistido,
            oidcUser.getAttributes(),
            oidcUser.getIdToken(),
            oidcUser.getUserInfo()
        );
    }
}