package cl.duoc.cmqdocs.backend.servicio;

import cl.duoc.cmqdocs.backend.dto.FeriadoDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;

/**
 * Cliente HTTP de la API pública de feriados (https://date.nager.at, sin clave).
 * Endpoint: GET /PublicHolidays/{anio}/CL. Es la misma API que consume la app Android.
 * Está separado del servicio para poder reemplazarlo por un mock en las pruebas.
 */
@Component
public class FeriadosClient {

    private final RestClient restClient;

    public FeriadosClient(RestClient.Builder builder,
                          @Value("${cmq.feriados.url:https://date.nager.at/api/v3}") String urlBase) {
        SimpleClientHttpRequestFactory tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(5_000);
        tiempos.setReadTimeout(10_000);
        this.restClient = builder.baseUrl(urlBase).requestFactory(tiempos).build();
    }

    /** Lanza RestClientException si no hay conexión o la API responde con error. */
    public List<FeriadoDto> obtener(int anio) {
        FeriadoDto[] respuesta = restClient.get()
                .uri("/PublicHolidays/{anio}/{pais}", anio, "CL")
                .retrieve()
                .body(FeriadoDto[].class);
        return respuesta == null ? List.of() : Arrays.asList(respuesta);
    }
}
