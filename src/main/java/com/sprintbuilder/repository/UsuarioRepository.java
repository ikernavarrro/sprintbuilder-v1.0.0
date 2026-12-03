package com.sprintbuilder.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.sprintbuilder.domain.Usuario;
import com.sprintbuilder.domain.enums.Proveedor;
import com.sprintbuilder.domain.enums.RolSistema;
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
// Busca un usuario por su dirección de correo electrónico exacta
Optional<Usuario> findByEmail(String email);
// Comprueba si ya existe un usuario registrado con el email indicado
boolean existsByEmail(String email);
// Comprueba si existe otro usuario distinto al ID indicado que ya utilice ese email (validación en edición)
boolean existsByEmailAndIdNot(String email, Long id);
// Busca un usuario por su identificador único de autenticación con Google
Optional<Usuario> findByGoogleId(String googleId);
// Comprueba si ya existe un usuario vinculado al googleId indicado
boolean existsByGoogleId(String googleId);
// Comprueba si existe otro usuario distinto al ID indicado que ya tenga asociado ese googleId (validación en edición)
boolean existsByGoogleIdAndIdNot(String googleId, Long id);
// Busca todos los usuarios cuya cuenta se encuentra activa (activo = true)
List<Usuario> findByActivoTrue();
// Busca los usuarios que tienen asignado un rol de sistema específico (ADMIN, MODERADOR, USUARIO)
List<Usuario> findByRolSistema(RolSistema rolSistema);
// Busca los usuarios según su proveedor de autenticación (LOCAL, GOOGLE, AMBOS)
List<Usuario> findByProveedor(Proveedor proveedor);
}