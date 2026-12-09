package cl.duoc.cmqdocs.backend.dto;

import java.time.LocalDate;
import java.util.List;

/** Resultado de GET /api/plazos: vencimiento de un plazo en días hábiles. */
public record PlazoDto(
        LocalDate desde,
        int diasHabiles,
        LocalDate vence,
        List<FeriadoDto> feriadosEnElPeriodo
) {
}
