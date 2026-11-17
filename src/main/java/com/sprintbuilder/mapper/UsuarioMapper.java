package com.sprintbuilder.mapper;

import org.springframework.stereotype.Component;

import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;

@Component
public class UsuarioMapper {

    /**
     * Convierte la entidad de base de datos a DTO de respuesta seguro.
     */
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

    /**
     * Convierte el DTO de entrada a una entidad nueva lista para persistir.
     * 
     * @param dto          Datos de la solicitud.
     * @param encodedHash  Contraseña ya encriptada en la capa Service.
     */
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
        
        // Asignación de rol por defecto si no viene especificado
        usuario.setRolSistema(dto.rolSistema() != null ? dto.rolSistema() : RolSistema.USUARIO);
        
        usuario.setActivo(true);
        usuario.setAvatarUrl(dto.avatarUrl());
        // fechaCreacion y ultimoAcceso se gestionan por @CreationTimestamp y eventos del sistema

        return usuario;
    }
}