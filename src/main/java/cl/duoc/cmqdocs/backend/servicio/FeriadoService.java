package cl.duoc.cmqdocs.backend.servicio;

import cl.duoc.cmqdocs.backend.dto.FeriadoDto;
import cl.duoc.cmqdocs.backend.dto.PlazoDto;
import cl.duoc.cmqdocs.backend.excepcion.ApiException;
import cl.duoc.cmqdocs.backend.reglas.Plazos;
import cl.duoc.cmqdocs.backend.reglas.Validaciones;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Feriados nacionales de Chile y cálculo de plazos en días hábiles.
 * Guarda en memoria la respuesta de cada año por 24 horas: los feriados casi no cambian y así
 * el servidor no consulta la API externa en cada solicitud. Si la API falla, usa la copia anterior.
 */
@Service
public class FeriadoService {

    private static final Duration VIGENCIA_CACHE = Duration.ofHours(24);

    private final FeriadosClient cliente;
    private final Clock reloj;
    private final Map<Integer, CacheAnio> cache = new ConcurrentHashMap<>();

    private record CacheAnio(List<FeriadoDto> feriados, Instant obtenido) {
    }

    public FeriadoService(FeriadosClient cliente, Clock reloj) {
        this.cliente = cliente;
        this.reloj = reloj;
    }

    /** Solo feriados nacionales (global = true), ordenados por fecha. Igual que FeriadoRepository de la app. */
    public List<FeriadoDto> feriados(int anio) {
        if (anio < 2000 || anio > 2100) {
            throw ApiException.validacion(Map.of("anio", "Usa un año entre 2000 y 2100"));
        }
        CacheAnio guardado = cache.get(anio);
        if (guardado != null && guardado.obtenido().plus(VIGENCIA_CACHE).isAfter(reloj.instant())) {
            return guardado.feriados();
        }
        try {
            List<FeriadoDto> nacionales = cliente.obtener(anio).stream()
                    .filter(FeriadoDto::global)
                    .sorted(Comparator.comparing(FeriadoDto::date))
                    .toList();
            cache.put(anio, new CacheAnio(nacionales, reloj.instant()));
            return nacionales;
        } catch (RestClientException e) {
            if (guardado != null) {
                return guardado.feriados();
            }
            throw ApiException.servicioNoDisponible(
                    "No se pudo consultar los feriados en este momento. Intenta nuevamente.");
        }
    }

    /**
     * Vencimiento de un plazo de [dias] días hábiles contado desde el día siguiente a [desde].
     * Si el plazo pasa al año siguiente, también considera los feriados de ese año.
     */
    public PlazoDto calcularPlazo(LocalDate desde, int dias) {
        String error = Validaciones.diasHabiles(dias);
        if (error != null) {
            throw ApiException.validacion(Map.of("dias", error));
        }
        List<FeriadoDto> considerados = new ArrayList<>(feriados(desde.getYear()));
        LocalDate vence = Plazos.sumarDiasHabiles(desde, dias, fechasDe(considerados));
        if (vence.getYear() > desde.getYear()) {
            considerados.addAll(feriados(desde.getYear() + 1));
            vence = Plazos.sumarDiasHabiles(desde, dias, fechasDe(considerados));
        }
        LocalDate fin = vence;
        List<FeriadoDto> enElPeriodo = considerados.stream()
                .filter(f -> {
                    LocalDate fecha = LocalDate.parse(f.date());
                    return fecha.isAfter(desde) && !fecha.isAfter(fin);
                })
                .toList();
        return new PlazoDto(desde, dias, vence, enElPeriodo);
    }

    private static Set<LocalDate> fechasDe(List<FeriadoDto> feriados) {
        return feriados.stream().map(f -> LocalDate.parse(f.date())).collect(Collectors.toSet());
    }
}
