package cl.duoc.cmqdocs.backend.servicio;

import cl.duoc.cmqdocs.backend.dto.PaginaDto;
import cl.duoc.cmqdocs.backend.dto.RegistroAuditoriaDto;
import cl.duoc.cmqdocs.backend.excepcion.ApiException;
import cl.duoc.cmqdocs.backend.modelo.AccionAuditoria;
import cl.duoc.cmqdocs.backend.modelo.RegistroAuditoria;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.repositorio.AuditoriaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** Trazabilidad: cada acción relevante queda guardada en la base de datos. */
@Service
public class AuditoriaService {

    private final AuditoriaRepository repositorio;
    private final Clock reloj;

    public AuditoriaService(AuditoriaRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    /**
     * REQUIRES_NEW: el registro se guarda en su propia transacción. Así, si la operación que se audita
     * falla o se deniega (y su transacción se revierte), el intento igual queda registrado.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String usuario, AccionAuditoria accion, String detalle) {
        repositorio.save(new RegistroAuditoria(LocalDateTime.now(reloj), recortar(usuario, 120), accion, recortar(detalle, 500)));
    }

    /** Solo TI y Ciberseguridad puede revisar el registro. Los más recientes primero. */
    public PaginaDto<RegistroAuditoriaDto> listar(Usuario usuario, AccionAuditoria accion, int pagina, int tamano) {
        if (!usuario.getRol().puedeVerAuditoria()) {
            registrar(usuario.getNombre(), AccionAuditoria.ACCESO_DENEGADO, "Registro de auditoría");
            throw ApiException.sinPermiso();
        }
        PageRequest solicitud = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), 200));
        Page<RegistroAuditoria> resultado = accion == null
                ? repositorio.findAllByOrderByIdDesc(solicitud)
                : repositorio.findByAccionOrderByIdDesc(accion, solicitud);
        return PaginaDto.desde(resultado, RegistroAuditoriaDto::desde);
    }

    private static String recortar(String texto, int maximo) {
        if (texto == null) return "";
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
