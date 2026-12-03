package com.sprintbuilder.mapper;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;

@Component
public class UsuarioMapper {

    public UsuarioResponseDTO toResponseDTO(Usuario entity) {
        if (entity == null) {
            return null;
        }

        return new UsuarioResponseDTO(
            entity.getId(),
            entity.getEmail(),
            entity.getGoogleId(),
            entity.getProveedor(),
            entity.getNombre(),
            entity.getApellidos(),
            entity.getRolSistema(),
            entity.getActivo(),
            entity.getAvatarUrl(),
            entity.getFechaCreacion(),
            entity.getUltimoAcceso()
        );
    }

    public List<UsuarioResponseDTO> toResponseDTOList(List<Usuario> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
            .map(this::toResponseDTO)
            .toList();
    }

    public Usuario toEntity(UsuarioRequestDTO dto, String encodedHash) {
        if (dto == null) {
            return null;
        }

        Usuario usuario = new Usuario();
        usuario.setEmail(dto.email());
        usuario.setGoogleId(dto.googleId());
        usuario.setHash(encodedHash);
        usuario.setProveedor(dto.proveedor());
        usuario.setNombre(dto.nombre());
        usuario.setApellidos(dto.apellidos());
        usuario.setRolSistema(dto.rolSistema() != null ? dto.rolSistema() : RolSistema.USUARIO);
        usuario.setActivo(true);
        usuario.setAvatarUrl(dto.avatarUrl());

        return usuario;
    }
}