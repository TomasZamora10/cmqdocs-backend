package cl.duoc.cmqdocs.backend.servicio;

import cl.duoc.cmqdocs.backend.dto.AvisoDto;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.reglas.Avisos;
import cl.duoc.cmqdocs.backend.repositorio.DocumentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Avisos del inicio: rechazados, vencidos y por vencer del propio expediente, y pendientes
 * de validación para jefatura y RRHH. La app puede mostrarlos y enviarlos como notificación.
 */
@Service
public class AvisoService {

    private final DocumentoRepository documentos;
    private final DocumentoService documentoService;
    private final Clock reloj;

    public AvisoService(DocumentoRepository documentos, DocumentoService documentoService, Clock reloj) {
        this.documentos = documentos;
        this.documentoService = documentoService;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<AvisoDto> avisosDe(Usuario usuario) {
        List<AvisoDto> avisos = new ArrayList<>();
        if (usuario.getFuncionarioId() != null) {
            avisos.addAll(Avisos.deDocumentos(documentos.buscarDeFuncionario(usuario.getFuncionarioId()), LocalDate.now(reloj)));
        }
        AvisoDto pendientes = Avisos.dePendientes(documentoService.contarPendientes(usuario));
        if (pendientes != null) {
            avisos.add(pendientes);
        }
        return avisos;
    }
}
