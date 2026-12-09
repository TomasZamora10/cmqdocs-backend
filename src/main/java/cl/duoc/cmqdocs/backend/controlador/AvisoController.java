package cl.duoc.cmqdocs.backend.controlador;

import cl.duoc.cmqdocs.backend.dto.AvisoDto;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.seguridad.AutenticacionInterceptor;
import cl.duoc.cmqdocs.backend.servicio.AvisoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AvisoController {

    private final AvisoService avisoService;

    public AvisoController(AvisoService avisoService) {
        this.avisoService = avisoService;
    }

    /** Avisos del usuario: rechazados, vencidos, por vencer (30 días) y pendientes de validación. */
    @GetMapping("/api/avisos")
    public List<AvisoDto> avisos(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario) {
        return avisoService.avisosDe(usuario);
    }
}
