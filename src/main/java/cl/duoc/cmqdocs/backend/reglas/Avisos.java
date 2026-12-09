package cl.duoc.cmqdocs.backend.reglas;

import cl.duoc.cmqdocs.backend.dto.AvisoDto;
import cl.duoc.cmqdocs.backend.dto.AvisoDto.TipoAviso;
import cl.duoc.cmqdocs.backend.modelo.Documento;
import cl.duoc.cmqdocs.backend.modelo.EstadoDocumento;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Reglas de avisos del caso CMQ (mismas que Avisos.kt de la app): documentos rechazados, vencidos,
 * por vencer y pendientes de validación. Funciones puras, probadas en AvisosTest.
 */
public final class Avisos {

    /** Días de anticipación con que se avisa un vencimiento. */
    public static final long DIAS_ANTICIPACION = 30;

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Avisos() {
    }

    /** Avisos sobre los documentos del propio expediente, ordenados por urgencia. */
    public static List<AvisoDto> deDocumentos(List<Documento> documentos, LocalDate hoy) {
        List<AvisoDto> avisos = new ArrayList<>();

        documentos.stream()
                .filter(d -> d.getEstado() == EstadoDocumento.RECHAZADO)
                .forEach(d -> avisos.add(new AvisoDto(
                        TipoAviso.RECHAZADO,
                        "Documento rechazado",
                        "\"" + d.getTitulo() + "\": "
                                + (d.getObservacion() != null ? d.getObservacion() : "revisa el motivo")
                                + ". Corrígelo y vuelve a cargarlo.",
                        "rechazado-" + d.getId())));

        // Un documento rechazado ya tiene su aviso; no se avisa además su vencimiento.
        List<Documento> vigentes = documentos.stream()
                .filter(d -> d.getEstado() != EstadoDocumento.RECHAZADO)
                .toList();

        vigentes.stream()
                .filter(d -> d.estaVencido(hoy))
                .forEach(d -> avisos.add(new AvisoDto(
                        TipoAviso.VENCIDO,
                        "Documento vencido",
                        "\"" + d.getTitulo() + "\" venció el " + formatear(d.getFechaVencimiento()) + ".",
                        "vencido-" + d.getId())));

        vigentes.stream()
                .filter(d -> d.venceProximamente(DIAS_ANTICIPACION, hoy))
                .sorted(Comparator.comparing(Documento::getFechaVencimiento))
                .forEach(d -> avisos.add(new AvisoDto(
                        TipoAviso.POR_VENCER,
                        "Documento por vencer",
                        "\"" + d.getTitulo() + "\" " + textoPlazo(d, hoy) + ".",
                        "porvencer-" + d.getId())));

        return avisos;
    }

    /** Aviso para quien valida: cuántos documentos esperan revisión. null si no hay ninguno. */
    public static AvisoDto dePendientes(int cantidad) {
        if (cantidad <= 0) return null;
        String mensaje = cantidad == 1
                ? "Hay 1 documento esperando tu revisión."
                : "Hay " + cantidad + " documentos esperando tu revisión.";
        return new AvisoDto(TipoAviso.PENDIENTES, "Pendientes de validación", mensaje, "pendientes");
    }

    public static String textoPlazo(Documento documento, LocalDate hoy) {
        LocalDate fecha = documento.getFechaVencimiento();
        if (fecha == null) return "";
        long dias = ChronoUnit.DAYS.between(hoy, fecha);
        if (dias == 0) return "vence hoy";
        if (dias == 1) return "vence mañana";
        return "vence en " + dias + " días (" + formatear(fecha) + ")";
    }

    private static String formatear(LocalDate fecha) {
        return fecha == null ? "" : fecha.format(FORMATO);
    }
}
