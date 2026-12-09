package cl.duoc.cmqdocs.backend.dto;

/**
 * Algo que requiere la atención del usuario. Igual a Aviso.kt de la app.
 *
 * @param clave identificador estable: evita repetir la misma notificación
 */
public record AvisoDto(TipoAviso tipo, String titulo, String mensaje, String clave) {

    public enum TipoAviso { RECHAZADO, VENCIDO, POR_VENCER, PENDIENTES }
}
