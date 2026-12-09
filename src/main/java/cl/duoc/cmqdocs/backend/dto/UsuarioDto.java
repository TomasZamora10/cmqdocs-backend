package cl.duoc.cmqdocs.backend.dto;

import cl.duoc.cmqdocs.backend.modelo.Rol;
import cl.duoc.cmqdocs.backend.modelo.Usuario;

/** Datos públicos del usuario (nunca incluye el hash de la contraseña). */
public record UsuarioDto(
        Integer id,
        String nombre,
        String correo,
        Rol rol,
        Integer funcionarioId,
        String centroSalud
) {
    public static UsuarioDto desde(Usuario u) {
        return new UsuarioDto(u.getId(), u.getNombre(), u.getCorreo(), u.getRol(), u.getFuncionarioId(), u.getCentroSalud());
    }
}
