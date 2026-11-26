package com.sprintbuilder.security;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username == null || username.isBlank()) {
            throw new UsernameNotFoundException("El email es obligatorio para iniciar sesión.");
        }

        String emailNormalizado = username.trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
            .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con email: " + emailNormalizado));

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new DisabledException("La cuenta del usuario está desactivada.");
        }

        if (usuario.getProveedor() == Proveedor.GOOGLE || usuario.getHash() == null || usuario.getHash().isBlank()) {
            throw new BadCredentialsException("Esta cuenta está configurada para iniciar sesión con Google.");
        }

        return new SprintBuilderUserDetails(usuario);
    }
}