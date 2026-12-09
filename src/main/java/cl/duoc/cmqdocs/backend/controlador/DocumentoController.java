package cl.duoc.cmqdocs.backend.controlador;

import cl.duoc.cmqdocs.backend.dto.DocumentoDto;
import cl.duoc.cmqdocs.backend.dto.DocumentoEdicionRequest;
import cl.duoc.cmqdocs.backend.dto.RechazoRequest;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.seguridad.AutenticacionInterceptor;
import cl.duoc.cmqdocs.backend.servicio.DocumentoService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/documentos")
public class DocumentoController {

    private final DocumentoService documentoService;

    public DocumentoController(DocumentoService documentoService) {
        this.documentoService = documentoService;
    }

    /** Pendientes de validación (jefatura: solo su centro; RRHH: todos). */
    @GetMapping("/pendientes")
    public List<DocumentoDto> pendientes(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario) {
        return documentoService.pendientes(usuario);
    }

    @GetMapping("/{id}")
    public DocumentoDto obtener(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                @PathVariable("id") Integer id) {
        return documentoService.obtener(usuario, id);
    }

    /** Edita título, tipo y vencimiento. Vuelve a quedar pendiente. No se puede editar un aprobado. */
    @PutMapping("/{id}")
    public DocumentoDto editar(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                               @PathVariable("id") Integer id,
                               @RequestBody DocumentoEdicionRequest cambios) {
        return documentoService.editar(usuario, id, cambios);
    }

    /** Reemplaza el archivo adjunto (multipart/form-data, campo "archivo"). */
    @PostMapping(path = "/{id}/archivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentoDto reemplazarArchivo(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                          @PathVariable("id") Integer id,
                                          @RequestParam(name = "archivo", required = false) MultipartFile archivo) {
        return documentoService.reemplazarArchivo(usuario, id, archivo);
    }

    /** Descarga o abre el archivo. Queda en la auditoría como "Apertura / descarga de archivo". */
    @GetMapping("/{id}/archivo")
    public ResponseEntity<Resource> descargar(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                              @PathVariable("id") Integer id) {
        DocumentoService.ArchivoDescarga archivo = documentoService.descargar(usuario, id);
        ContentDisposition disposicion = ContentDisposition.inline()
                .filename(archivo.nombre(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.tipoMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(archivo.recurso());
    }

    @PostMapping("/{id}/aprobar")
    public DocumentoDto aprobar(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                @PathVariable("id") Integer id) {
        return documentoService.aprobar(usuario, id);
    }

    /** Cuerpo: {"motivo": "..."} con al menos 10 caracteres. */
    @PostMapping("/{id}/rechazar")
    public DocumentoDto rechazar(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                 @PathVariable("id") Integer id,
                                 @RequestBody(required = false) RechazoRequest solicitud) {
        return documentoService.rechazar(usuario, id, solicitud == null ? null : solicitud.motivo());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                         @PathVariable("id") Integer id) {
        documentoService.eliminar(usuario, id);
        return ResponseEntity.noContent().build();
    }
}
