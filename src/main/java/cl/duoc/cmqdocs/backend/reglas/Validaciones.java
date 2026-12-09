package cl.duoc.cmqdocs.backend.reglas;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;

/**
 * Mismas reglas y mensajes que Validaciones.kt y TiposArchivo.kt de la app.
 * El servidor las repite porque nunca debe confiar en que el cliente ya validó.
 * Funciones puras: devuelven null si el valor es válido, o el mensaje de error.
 */
public final class Validaciones {

    public static final Set<String> EXTENSIONES_PERMITIDAS = Set.of("pdf", "jpg", "jpeg", "png");

    /** 10 MB. */
    public static final long TAMANO_MAXIMO_BYTES = 10L * 1024 * 1024;

    private Validaciones() {
    }

    public static String titulo(String valor) {
        if (valor == null || valor.isBlank()) return "El título es obligatorio";
        int largo = valor.trim().length();
        if (largo < 3) return "Usa al menos 3 caracteres";
        if (largo > 80) return "Usa máximo 80 caracteres";
        return null;
    }

    public static String tipo(Object tipo) {
        return tipo == null ? "Selecciona el tipo de documento" : null;
    }

    public static String nombreArchivo(String nombre) {
        if (nombre == null || nombre.isBlank()) return "Adjunta un archivo o captura el documento con la cámara";
        return EXTENSIONES_PERMITIDAS.contains(extension(nombre)) ? null : "Formato no permitido. Usa PDF, JPG o PNG";
    }

    public static String tamano(long bytes) {
        if (bytes == 0L) return "El archivo está vacío";
        if (bytes > TAMANO_MAXIMO_BYTES) return "El archivo supera los 10 MB";
        return null;
    }

    /** Regla de negocio: no se aceptan documentos que ya están vencidos. */
    public static String fechaVencimiento(LocalDate fecha, boolean obligatoria, LocalDate hoy) {
        if (fecha == null) return obligatoria ? "Este tipo de documento requiere fecha de vencimiento" : null;
        return fecha.isBefore(hoy) ? "No se pueden cargar documentos ya vencidos" : null;
    }

    public static String motivoRechazo(String valor) {
        if (valor == null || valor.isBlank()) return "Indica el motivo para que el funcionario pueda corregirlo";
        if (valor.trim().length() < 10) return "Describe el motivo con al menos 10 caracteres";
        return null;
    }

    /** Plazo en días hábiles: número entero entre 1 y 60. */
    public static String diasHabiles(int dias) {
        return (dias < 1 || dias > 60) ? "Usa un plazo entre 1 y 60 días hábiles" : null;
    }

    public static String extension(String nombre) {
        if (nombre == null) return "";
        int punto = nombre.lastIndexOf('.');
        return punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
    }

    /** Tipo MIME con que se entrega el archivo al descargarlo. */
    public static String mimeDe(String nombre) {
        return switch (extension(nombre)) {
            case "pdf" -> "application/pdf";
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            default -> "application/octet-stream";
        };
    }
}
