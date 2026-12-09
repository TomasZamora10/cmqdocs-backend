package cl.duoc.cmqdocs.backend.dto;

/** Cuerpo de POST /api/auth/login. Igual a LoginRequest(correo, clave) de la app. */
public record LoginRequest(String correo, String clave) {
}
