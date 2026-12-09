package cl.duoc.cmqdocs.backend.dto;

import cl.duoc.cmqdocs.backend.modelo.AccionAuditoria;
import cl.duoc.cmqdocs.backend.modelo.RegistroAuditoria;

import java.time.format.DateTimeFormatter;

/** Igual a RegistroAcceso.kt de la app; fechaHora en formato yyyy-MM-dd HH:mm:ss. */
public record RegistroAuditoriaDto(
        Long id,
        String fechaHora,
        String usuario,
        AccionAuditoria accion,
        String accionEtiqueta,
        String detalle
) {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static RegistroAuditoriaDto desde(RegistroAuditoria r) {
        return new RegistroAuditoriaDto(r.getId(), r.getFechaHora().format(FORMATO), r.getUsuario(),
                r.getAccion(), r.getAccion().getEtiqueta(), r.getDetalle());
    }
}
