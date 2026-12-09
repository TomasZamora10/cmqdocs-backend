package cl.duoc.cmqdocs.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Cuerpo de todas las respuestas de error.
 *
 * @param codigo  código HTTP (400, 401, 403, 404, 409, 413, 423, 503...)
 * @param mensaje texto pensado para mostrarse al usuario
 * @param errores errores por campo (solo en validaciones), por ejemplo {"titulo": "Usa al menos 3 caracteres"}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorDto(int codigo, String mensaje, Map<String, String> errores, String fechaHora) {
}
