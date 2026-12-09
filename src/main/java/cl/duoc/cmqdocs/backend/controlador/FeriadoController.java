package cl.duoc.cmqdocs.backend.controlador;

import cl.duoc.cmqdocs.backend.dto.FeriadoDto;
import cl.duoc.cmqdocs.backend.dto.PlazoDto;
import cl.duoc.cmqdocs.backend.servicio.FeriadoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class FeriadoController {

    private final FeriadoService feriadoService;
    private final Clock reloj;

    public FeriadoController(FeriadoService feriadoService, Clock reloj) {
        this.feriadoService = feriadoService;
        this.reloj = reloj;
    }

    /** Feriados nacionales del año. 503 si la API pública no responde y no hay copia guardada. */
    @GetMapping("/feriados/{anio}")
    public List<FeriadoDto> feriados(@PathVariable("anio") int anio) {
        return feriadoService.feriados(anio);
    }

    /** Ejemplo: /api/plazos?desde=2026-11-28&dias=7 -> vence 2026-12-09 (salta el feriado del 8/12). */
    @GetMapping("/plazos")
    public PlazoDto plazo(@RequestParam(name = "desde", required = false)
                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                          @RequestParam(name = "dias") int dias) {
        return feriadoService.calcularPlazo(desde != null ? desde : LocalDate.now(reloj), dias);
    }
}
