package cl.duoc.cmqdocs.backend.dto;

import cl.duoc.cmqdocs.backend.modelo.Documento;
import cl.duoc.cmqdocs.backend.modelo.EstadoDocumento;
import cl.duoc.cmqdocs.backend.modelo.TipoDocumento;

import java.time.LocalDate;

/**
 * Mismos campos que Documento.kt de la app. Agrega funcionarioNombre, tieneArchivo y tamanoBytes,
 * que la app puede ignorar (Gson descarta las claves que no conoce).
 */
public record DocumentoDto(
        Integer id,
        Integer funcionarioId,
        String funcionarioNombre,
        String titulo,
        TipoDocumento tipo,
        EstadoDocumento estado,
        String nombreArchivo,
        LocalDate fechaCarga,
        String cargadoPor,
        LocalDate fechaVencimiento,
        String observacion,
        boolean tieneArchivo,
        Long tamanoBytes
) {
    public static DocumentoDto desde(Documento d) {
        return new DocumentoDto(d.getId(), d.getFuncionario().getId(), d.getFuncionario().getNombre(),
                d.getTitulo(), d.getTipo(), d.getEstado(), d.getNombreArchivo(), d.getFechaCarga(),
                d.getCargadoPor(), d.getFechaVencimiento(), d.getObservacion(), d.tieneArchivo(), d.getTamanoBytes());
    }
}
