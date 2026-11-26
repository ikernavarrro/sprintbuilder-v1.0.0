package com.sprintbuilder.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import com.sprintbuilder.domain.Usuario;

public class SprintBuilderUserDetails implements UserDetails, OidcUser {

    private final Long id;
    private final String email;
    private final String passwordHash;
    private final String nombre;
    private final boolean activo;
    private final Collection<? extends GrantedAuthority> authorities;
    private final Map<String, Object> attributes;
    private final OidcIdToken idToken;
    private final OidcUserInfo userInfo;

    public SprintBuilderUserDetails(Usuario usuario) {
        this(usuario, Map.of(), null, null);
    }

    public SprintBuilderUserDetails(
            Usuario usuario,
            Map<String, Object> attributes,
            OidcIdToken idToken,
            OidcUserInfo userInfo) {
        this.id = usuario.getId();
        this.email = usuario.getEmail();
        this.passwordHash = usuario.getHash();
        this.nombre = usuario.getNombre();
        this.activo = Boolean.TRUE.equals(usuario.getActivo());
        String rol = (usuario.getRolSistema() != null) ? usuario.getRolSistema().name() : "USUARIO";
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + rol));
        this.attributes = (attributes != null) ? attributes : Map.of();
        this.idToken = idToken;
        this.userInfo = userInfo;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getNombre() {
        return nombre;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return activo;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return activo;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public Map<String, Object> getClaims() {
        return attributes;
    }

    @Override
    public OidcUserInfo getUserInfo() {
        return userInfo;
    }

    @Override
    public OidcIdToken getIdToken() {
        return idToken;
    }

    @Override
    public String getName() {
        return email;
    }
}