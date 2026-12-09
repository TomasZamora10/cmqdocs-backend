package cl.duoc.cmqdocs.backend.excepcion;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Error de negocio con su código HTTP. El ManejadorErrores lo convierte en un ErrorDto.
 * Los mensajes son los mismos que muestra la app Android.
 */
public class ApiException extends RuntimeException {

    public static final String MENSAJE_SIN_PERMISO = "No tienes permiso para esta acción.";
    public static final String MENSAJE_SESION_EXPIRADA = "Tu sesión expiró. Inicia sesión nuevamente.";

    private final HttpStatus estado;
    private final transient Map<String, String> errores;

    public ApiException(HttpStatus estado, String mensaje) {
        this(estado, mensaje, null);
    }

    public ApiException(HttpStatus estado, String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.estado = estado;
        this.errores = errores;
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public Map<String, String> getErrores() {
        return errores;
    }

    // ---------- Fábricas ----------

    public static ApiException noAutenticado(String mensaje) {
        return new ApiException(HttpStatus.UNAUTHORIZED, mensaje);
    }

    public static ApiException sinPermiso() {
        return new ApiException(HttpStatus.FORBIDDEN, MENSAJE_SIN_PERMISO);
    }

    public static ApiException sinPermiso(String mensaje) {
        return new ApiException(HttpStatus.FORBIDDEN, mensaje);
    }

    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, mensaje);
    }

    public static ApiException conflicto(String mensaje) {
        return new ApiException(HttpStatus.CONFLICT, mensaje);
    }

    public static ApiException bloqueado(String mensaje) {
        return new ApiException(HttpStatus.LOCKED, mensaje);
    }

    public static ApiException solicitudInvalida(String mensaje) {
        return new ApiException(HttpStatus.BAD_REQUEST, mensaje);
    }

    /** Errores por campo, por ejemplo {"titulo": "Usa al menos 3 caracteres"}. */
    public static ApiException validacion(Map<String, String> errores) {
        String mensaje = errores.size() == 1 ? errores.values().iterator().next() : "Revisa los datos ingresados";
        return new ApiException(HttpStatus.BAD_REQUEST, mensaje, errores);
    }

    public static ApiException servicioNoDisponible(String mensaje) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
    }
}
