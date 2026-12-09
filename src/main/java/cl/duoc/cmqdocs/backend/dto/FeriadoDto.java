package cl.duoc.cmqdocs.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Feriado legal de Chile, tal como lo entrega https://date.nager.at/api/v3/PublicHolidays/{anio}/CL.
 * Mismos campos que Feriado.kt de la app; el resto de las claves del JSON se ignora.
 *
 * @param date      fecha ISO (yyyy-MM-dd)
 * @param localName nombre en español, por ejemplo "Fiestas Patrias"
 * @param global    true = feriado nacional; false = solo en algunas regiones
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FeriadoDto(String date, String localName, boolean global) {
}
