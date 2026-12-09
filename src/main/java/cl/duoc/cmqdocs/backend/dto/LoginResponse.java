package cl.duoc.cmqdocs.backend.dto;

/** Respuesta del login. Igual a LoginResponse(token, usuario) de la app. */
public record LoginResponse(String token, UsuarioDto usuario) {
}
