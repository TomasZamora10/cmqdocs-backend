package cl.duoc.cmqdocs.backend.controlador;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Ruta pública para comprobar que el servidor está arriba: http://localhost:8080/api/salud */
@RestController
public class SaludController {

    @GetMapping("/api/salud")
    public Map<String, String> salud() {
        return Map.of("estado", "OK", "servicio", "cmqdocs-backend");
    }
}
