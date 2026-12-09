package cl.duoc.cmqdocs.backend.controlador;

import cl.duoc.cmqdocs.backend.dto.DocumentoDto;
import cl.duoc.cmqdocs.backend.dto.FuncionarioDto;
import cl.duoc.cmqdocs.backend.modelo.TipoDocumento;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.seguridad.AutenticacionInterceptor;
import cl.duoc.cmqdocs.backend.servicio.DocumentoService;
import cl.duoc.cmqdocs.backend.servicio.FuncionarioService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

/** GET funcionarios y GET funcionarios/{id} son las mismas rutas de ApiService.kt. */
@RestController
@RequestMapping("/api/funcionarios")
public class FuncionarioController {

    private final FuncionarioService funcionarioService;
    private final DocumentoService documentoService;

    public FuncionarioController(FuncionarioService funcionarioService, DocumentoService documentoService) {
        this.funcionarioService = funcionarioService;
        this.documentoService = documentoService;
    }

    /** Funcionarios visibles para el perfil. 403 para funcionario y TI. Filtro opcional ?q=texto. */
    @GetMapping
    public List<FuncionarioDto> listar(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                       @RequestParam(name = "q", required = false) String busqueda) {
        return funcionarioService.listar(usuario, busqueda);
    }

    @GetMapping("/{id}")
    public FuncionarioDto obtener(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                  @PathVariable("id") Integer id) {
        return funcionarioService.obtener(usuario, id);
    }

    /** Expediente: documentos del funcionario. */
    @GetMapping("/{id}/documentos")
    public List<DocumentoDto> documentos(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                         @PathVariable("id") Integer id) {
        return documentoService.listarDeFuncionario(usuario, id);
    }

    /**
     * Carga un documento (multipart/form-data): titulo, tipo, fechaVencimiento (yyyy-MM-dd, opcional
     * según el tipo) y archivo (PDF, JPG o PNG, máximo 10 MB). Queda "Pendiente de validación".
     */
    @PostMapping(path = "/{id}/documentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentoDto cargar(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                               @PathVariable("id") Integer id,
                               @RequestParam(name = "titulo", required = false) String titulo,
                               @RequestParam(name = "tipo", required = false) TipoDocumento tipo,
                               @RequestParam(name = "fechaVencimiento", required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaVencimiento,
                               @RequestParam(name = "archivo", required = false) MultipartFile archivo) {
        return documentoService.crear(usuario, id, titulo, tipo, fechaVencimiento, archivo);
    }
}
