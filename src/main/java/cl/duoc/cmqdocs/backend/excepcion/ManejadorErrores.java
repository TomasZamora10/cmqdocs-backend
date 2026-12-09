package cl.duoc.cmqdocs.backend.excepcion;

import cl.duoc.cmqdocs.backend.dto.ErrorDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Convierte cualquier error en un JSON {codigo, mensaje, errores?, fechaHora} con el código HTTP correcto.
 * Nunca devuelve trazas internas al cliente.
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorDto> api(ApiException e) {
        return responder(e.getEstado().value(), e.getMessage(), e.getErrores());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorDto> archivoMuyGrande(MaxUploadSizeExceededException e) {
        return responder(HttpStatus.PAYLOAD_TOO_LARGE.value(), "El archivo supera los 10 MB",
                Map.of("archivo", "El archivo supera los 10 MB"));
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ErrorDto> multipart(MultipartException e) {
        return responder(400, "Envía el archivo como multipart/form-data en el campo 'archivo'", null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorDto> tipoInvalido(MethodArgumentTypeMismatchException e) {
        String campo = e.getName();
        return responder(400, "Valor no válido para '" + campo + "'", Map.of(campo, "Valor no válido"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDto> jsonInvalido(HttpMessageNotReadableException e) {
        return responder(400, "El cuerpo de la solicitud no es un JSON válido o tiene un valor no permitido", null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorDto> faltaParametro(MissingServletRequestParameterException e) {
        String campo = e.getParameterName();
        return responder(400, "Falta el campo '" + campo + "'", Map.of(campo, "Campo obligatorio"));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorDto> faltaParte(MissingServletRequestPartException e) {
        String campo = e.getRequestPartName();
        return responder(400, "Falta el campo '" + campo + "'", Map.of(campo, "Campo obligatorio"));
    }

    /** Errores estándar de Spring MVC (404 de ruta, 405, 415...) y errores inesperados (500). */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDto> otro(Exception e) {
        if (e instanceof ErrorResponse respuesta) {
            int codigo = respuesta.getStatusCode().value();
            return responder(codigo, mensajePorCodigo(codigo), null);
        }
        log.error("Error inesperado", e);
        return responder(500, "Ocurrió un error inesperado. Intenta nuevamente.", null);
    }

    private static String mensajePorCodigo(int codigo) {
        return switch (codigo) {
            case 404 -> "No se encontró la ruta solicitada.";
            case 405 -> "Método HTTP no permitido en esta ruta.";
            case 406 -> "Formato de respuesta no disponible.";
            case 415 -> "Tipo de contenido no soportado.";
            default -> codigo >= 500 ? "Error del servidor. Intenta más tarde." : "Solicitud no válida.";
        };
    }

    private static ResponseEntity<ErrorDto> responder(int codigo, String mensaje, Map<String, String> errores) {
        ErrorDto cuerpo = new ErrorDto(codigo, mensaje, errores, LocalDateTime.now().format(FORMATO));
        return ResponseEntity.status(codigo).body(cuerpo);
    }
}
