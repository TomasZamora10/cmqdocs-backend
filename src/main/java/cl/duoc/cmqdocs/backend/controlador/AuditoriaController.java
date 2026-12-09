package cl.duoc.cmqdocs.backend.controlador;

import cl.duoc.cmqdocs.backend.dto.PaginaDto;
import cl.duoc.cmqdocs.backend.dto.RegistroAuditoriaDto;
import cl.duoc.cmqdocs.backend.modelo.AccionAuditoria;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.seguridad.AutenticacionInterceptor;
import cl.duoc.cmqdocs.backend.servicio.AuditoriaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Registro de accesos. Solo para el perfil TI y Ciberseguridad. */
@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    /** Ejemplo: /api/auditoria?pagina=0&tamano=50&accion=ACCESO_DENEGADO */
    @GetMapping
    public PaginaDto<RegistroAuditoriaDto> listar(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                                  @RequestParam(name = "accion", required = false) AccionAuditoria accion,
                                                  @RequestParam(name = "pagina", defaultValue = "0") int pagina,
                                                  @RequestParam(name = "tamano", defaultValue = "50") int tamano) {
        return auditoriaService.listar(usuario, accion, pagina, tamano);
    }
}
