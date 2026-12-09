package cl.duoc.cmqdocs.backend.reglas;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/** Reglas de plazos de entrega (mismas que Plazos.kt de la app). Funciones puras, probadas en PlazosTest. */
public final class Plazos {

    private Plazos() {
    }

    /** Un día es hábil si no es sábado, domingo ni feriado. */
    public static boolean esDiaHabil(LocalDate fecha, Set<LocalDate> feriados) {
        return fecha.getDayOfWeek() != DayOfWeek.SATURDAY
                && fecha.getDayOfWeek() != DayOfWeek.SUNDAY
                && !feriados.contains(fecha);
    }

    /**
     * Fecha en que vence un plazo de [dias] días hábiles contado desde el día siguiente a [desde].
     * Ejemplo: recibido el viernes con plazo 1, vence el lunes (si no es feriado).
     */
    public static LocalDate sumarDiasHabiles(LocalDate desde, int dias, Set<LocalDate> feriados) {
        if (dias < 1) {
            throw new IllegalArgumentException("El plazo debe ser de al menos 1 día hábil");
        }
        LocalDate fecha = desde;
        int contados = 0;
        while (contados < dias) {
            fecha = fecha.plusDays(1);
            if (esDiaHabil(fecha, feriados)) {
                contados++;
            }
        }
        return fecha;
    }
}
