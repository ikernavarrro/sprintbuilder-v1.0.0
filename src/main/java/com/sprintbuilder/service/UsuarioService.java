package com.sprintbuilder.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprintbuilder.domain.Notificacion;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolSistema;
import com.sprintbuilder.domain.enums.TipoNotificacion;
import com.sprintbuilder.dto.UsuarioRequestDTO;
import com.sprintbuilder.dto.UsuarioResponseDTO;
import com.sprintbuilder.exception.OperacionNoPermitidaException;
import com.sprintbuilder.exception.RecursoDuplicadoException;
import com.sprintbuilder.exception.RecursoNoEncontradoException;
import com.sprintbuilder.exception.ReglaNegocioException;
import com.sprintbuilder.mapper.UsuarioMapper;
import com.sprintbuilder.repository.NotificacionRepository;
import com.sprintbuilder.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final NotificacionRepository notificacionRepository;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            NotificacionRepository notificacionRepository,
            UsuarioMapper usuarioMapper,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.notificacionRepository = notificacionRepository;
        this.usuarioMapper = usuarioMapper;
        this.passwordEncoder = passwordEncoder;
    }

    // Obtiene todos los usuarios registrados
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listarTodos() {
        return usuarioMapper.toResponseDTOList(usuarioRepository.findAll());
    }

    // Obtiene únicamente los usuarios activos
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listarActivos() {
        return usuarioMapper.toResponseDTOList(usuarioRepository.findByActivoTrue());
    }

    // Busca un usuario por ID o lanza excepción 404
    @Transactional(readOnly = true)
    public UsuarioResponseDTO obtenerPorId(Long id) {
        return usuarioMapper.toResponseDTO(buscarEntidadPorId(id));
    }

    // Busca un usuario por email normalizado
    @Transactional(readOnly = true)
    public UsuarioResponseDTO obtenerPorEmail(String email) {
        String emailNormalizado = normalizarEmail(email);
        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
            .orElseThrow(() -> new RecursoNoEncontradoException("No existe ningún usuario con email: " + emailNormalizado));
        return usuarioMapper.toResponseDTO(usuario);
    }

    // Filtra usuarios por rol de sistema (ADMIN, MODERADOR, USUARIO)
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listarPorRolSistema(RolSistema rolSistema) {
        return usuarioMapper.toResponseDTOList(usuarioRepository.findByRolSistema(rolSistema));
    }

    // Registra un usuario validando unicidad de email/googleId y coherencia de proveedor
    @Transactional
    public UsuarioResponseDTO crear(UsuarioRequestDTO dto) {
        String emailNormalizado = normalizarEmail(dto.email());
        String googleIdLimpio = limpiarTexto(dto.googleId());
        String passwordLimpia = limpiarTexto(dto.password());

        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new RecursoDuplicadoException("Ya existe un usuario registrado con el email: " + emailNormalizado);
        }
        if (googleIdLimpio != null && usuarioRepository.existsByGoogleId(googleIdLimpio)) {
            throw new RecursoDuplicadoException("Ya existe un usuario vinculado al identificador de Google indicado.");
        }

        String encodedHash = (passwordLimpia != null) ? passwordEncoder.encode(passwordLimpia) : null;
        validarCoherenciaProveedor(dto.proveedor(), encodedHash, googleIdLimpio);

        Usuario usuario = usuarioMapper.toEntity(dto, encodedHash);
        usuario.setEmail(emailNormalizado);
        usuario.setGoogleId(googleIdLimpio);
        usuario.setActivo(true);

        Usuario guardado = usuarioRepository.save(usuario);
        crearNotificacionSistema(guardado, "Bienvenido a SprintBuilder, " + guardado.getNombre() + ". Tu cuenta está lista.");
        return usuarioMapper.toResponseDTO(guardado);
    }

    // Flujo preparado para Google OAuth2: inicia sesión, crea cuenta GOOGLE o vincula LOCAL -> AMBOS
    @Transactional
    public UsuarioResponseDTO procesarLoginOAuth2Google(
            String email,
            String googleId,
            String nombre,
            String apellidos,
            String avatarUrl) {
        String emailNormalizado = normalizarEmail(email);
        String googleIdLimpio = limpiarTexto(googleId);

        if (googleIdLimpio == null) {
            throw new ReglaNegocioException("El identificador de Google (sub) es obligatorio para iniciar sesión con Google.");
        }

        // 1. Si ya existe por googleId, validar que esté activo y registrar acceso
        Usuario porGoogle = usuarioRepository.findByGoogleId(googleIdLimpio).orElse(null);
        if (porGoogle != null) {
            validarUsuarioActivo(porGoogle);
            porGoogle.setUltimoAcceso(LocalDateTime.now());
            if (porGoogle.getAvatarUrl() == null && avatarUrl != null) {
                porGoogle.setAvatarUrl(avatarUrl);
            }
            return usuarioMapper.toResponseDTO(usuarioRepository.save(porGoogle));
        }

        // 2. Si existe por email (cuenta LOCAL previa), vincular automáticamente pasando a AMBOS
        Usuario porEmail = usuarioRepository.findByEmail(emailNormalizado).orElse(null);
        if (porEmail != null) {
            validarUsuarioActivo(porEmail);
            porEmail.setGoogleId(googleIdLimpio);
            porEmail.setProveedor(porEmail.getHash() != null ? Proveedor.AMBOS : Proveedor.GOOGLE);
            if (porEmail.getAvatarUrl() == null && avatarUrl != null) {
                porEmail.setAvatarUrl(avatarUrl);
            }
            porEmail.setUltimoAcceso(LocalDateTime.now());
            Usuario vinculado = usuarioRepository.save(porEmail);
            crearNotificacionSistema(vinculado, "Tu cuenta local ha sido vinculada automáticamente con Google.");
            return usuarioMapper.toResponseDTO(vinculado);
        }

        // 3. Si no existe, crear cuenta nueva con proveedor GOOGLE
        Usuario nuevo = new Usuario();
        nuevo.setEmail(emailNormalizado);
        nuevo.setGoogleId(googleIdLimpio);
        nuevo.setHash(null);
        nuevo.setProveedor(Proveedor.GOOGLE);
        nuevo.setNombre(nombre != null && !nombre.isBlank() ? nombre.trim() : emailNormalizado);
        nuevo.setApellidos(limpiarTexto(apellidos));
        nuevo.setRolSistema(RolSistema.USUARIO);
        nuevo.setActivo(true);
        nuevo.setAvatarUrl(limpiarTexto(avatarUrl));
        nuevo.setUltimoAcceso(LocalDateTime.now());

        Usuario guardado = usuarioRepository.save(nuevo);
        crearNotificacionSistema(guardado, "Bienvenido a SprintBuilder, " + guardado.getNombre() + ". Cuenta creada con Google.");
        return usuarioMapper.toResponseDTO(guardado);
    }

    // Actualiza datos del usuario comprobando permisos (propio usuario o ADMIN) y restricciones únicas
    @Transactional
    public UsuarioResponseDTO actualizar(Long id, UsuarioRequestDTO dto, Long idUsuarioSolicitante) {
        Usuario existente = buscarEntidadPorId(id);
        validarPermisoPropioOAdmin(id, idUsuarioSolicitante);

        String emailNormalizado = normalizarEmail(dto.email());
        String googleIdLimpio = limpiarTexto(dto.googleId());
        String passwordLimpia = limpiarTexto(dto.password());

        if (usuarioRepository.existsByEmailAndIdNot(emailNormalizado, id)) {
            throw new RecursoDuplicadoException("El email ya está en uso por otro usuario: " + emailNormalizado);
        }
        if (googleIdLimpio != null && usuarioRepository.existsByGoogleIdAndIdNot(googleIdLimpio, id)) {
            throw new RecursoDuplicadoException("El identificador de Google ya está vinculado a otro usuario.");
        }

        String nuevoHash = (passwordLimpia != null)
            ? passwordEncoder.encode(passwordLimpia)
            : existente.getHash();

        validarCoherenciaProveedor(dto.proveedor(), nuevoHash, googleIdLimpio);

        existente.setEmail(emailNormalizado);
        existente.setGoogleId(googleIdLimpio);
        existente.setHash(nuevoHash);
        existente.setProveedor(dto.proveedor());
        existente.setNombre(dto.nombre().trim());
        existente.setApellidos(limpiarTexto(dto.apellidos()));
        existente.setAvatarUrl(limpiarTexto(dto.avatarUrl()));

        // Solo un ADMIN puede cambiar el rol de sistema
        if (dto.rolSistema() != null && dto.rolSistema() != existente.getRolSistema()) {
            validarEsAdmin(idUsuarioSolicitante);
            existente.setRolSistema(dto.rolSistema());
            crearNotificacionSistema(existente, "Tu rol de sistema ha sido actualizado a " + dto.rolSistema() + ".");
        }

        return usuarioMapper.toResponseDTO(usuarioRepository.save(existente));
    }

    // Registra la fecha y hora del último acceso asegurando coherencia con fechaCreacion
    @Transactional
    public UsuarioResponseDTO registrarUltimoAcceso(Long id) {
        Usuario usuario = buscarEntidadPorId(id);
        validarUsuarioActivo(usuario);
        LocalDateTime ahora = LocalDateTime.now();
        if (usuario.getFechaCreacion() != null && ahora.isBefore(usuario.getFechaCreacion())) {
            ahora = usuario.getFechaCreacion();
        }
        usuario.setUltimoAcceso(ahora);
        return usuarioMapper.toResponseDTO(usuarioRepository.save(usuario));
    }

    // Borrado lógico: marca la cuenta como inactiva (activo = false)
    @Transactional
    public void desactivar(Long id, Long idUsuarioSolicitante) {
        validarPermisoPropioOAdmin(id, idUsuarioSolicitante);
        Usuario usuario = buscarEntidadPorId(id);
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new ReglaNegocioException("El usuario ya se encuentra desactivado.");
        }
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
    }

    // Reactiva una cuenta previamente desactivada (solo ADMIN)
    @Transactional
    public UsuarioResponseDTO reactivar(Long id, Long idUsuarioSolicitante) {
        validarEsAdmin(idUsuarioSolicitante);
        Usuario usuario = buscarEntidadPorId(id);
        usuario.setActivo(true);
        Usuario guardado = usuarioRepository.save(usuario);
        crearNotificacionSistema(guardado, "Tu cuenta ha sido reactivada por un administrador.");
        return usuarioMapper.toResponseDTO(guardado);
    }

    private Usuario buscarEntidadPorId(Long id) {
        return usuarioRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado con ID: " + id));
    }

    private void validarUsuarioActivo(Usuario usuario) {
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new ReglaNegocioException("La cuenta del usuario está desactivada y no puede operar.");
        }
    }

    private void validarCoherenciaProveedor(Proveedor proveedor, String hash, String googleId) {
        if (proveedor == null) {
            throw new ReglaNegocioException("El proveedor de autenticación es obligatorio.");
        }
        switch (proveedor) {
            case LOCAL -> {
                if (hash == null || hash.isBlank()) {
                    throw new ReglaNegocioException("Un usuario con proveedor LOCAL requiere contraseña.");
                }
            }
            case GOOGLE -> {
                if (googleId == null || googleId.isBlank()) {
                    throw new ReglaNegocioException("Un usuario con proveedor GOOGLE requiere googleId.");
                }
            }
            case AMBOS -> {
                if (hash == null || hash.isBlank() || googleId == null || googleId.isBlank()) {
                    throw new ReglaNegocioException("Un usuario con proveedor AMBOS requiere contraseña y googleId.");
                }
            }
        }
    }

    private void validarPermisoPropioOAdmin(Long idObjetivo, Long idSolicitante) {
        if (idSolicitante == null || idObjetivo.equals(idSolicitante)) {
            return;
        }
        validarEsAdmin(idSolicitante);
    }

    private void validarEsAdmin(Long idSolicitante) {
        if (idSolicitante == null) {
            throw new OperacionNoPermitidaException("Se requiere identificar al usuario solicitante para esta operación.");
        }
        Usuario solicitante = buscarEntidadPorId(idSolicitante);
        if (solicitante.getRolSistema() != RolSistema.ADMIN) {
            throw new OperacionNoPermitidaException("Solo un administrador del sistema puede realizar esta operación.");
        }
    }

    private void crearNotificacionSistema(Usuario usuario, String mensaje) {
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(usuario);
        notificacion.setTipo(TipoNotificacion.SISTEMA);
        notificacion.setMensaje(mensaje);
        notificacion.setLeido(false);
        notificacionRepository.save(notificacion);
    }

    private String normalizarEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ReglaNegocioException("El email es obligatorio.");
        }
        return email.trim().toLowerCase();
    }

    private String limpiarTexto(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}