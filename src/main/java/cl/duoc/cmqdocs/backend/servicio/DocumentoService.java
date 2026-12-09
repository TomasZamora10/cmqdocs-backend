package cl.duoc.cmqdocs.backend.servicio;

import cl.duoc.cmqdocs.backend.dto.DocumentoDto;
import cl.duoc.cmqdocs.backend.dto.DocumentoEdicionRequest;
import cl.duoc.cmqdocs.backend.excepcion.ApiException;
import cl.duoc.cmqdocs.backend.modelo.AccionAuditoria;
import cl.duoc.cmqdocs.backend.modelo.Documento;
import cl.duoc.cmqdocs.backend.modelo.EstadoDocumento;
import cl.duoc.cmqdocs.backend.modelo.Funcionario;
import cl.duoc.cmqdocs.backend.modelo.Rol;
import cl.duoc.cmqdocs.backend.modelo.TipoDocumento;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.reglas.Validaciones;
import cl.duoc.cmqdocs.backend.repositorio.DocumentoRepository;
import cl.duoc.cmqdocs.backend.repositorio.FuncionarioRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CRUD de documentos con permisos y trazabilidad. Es el DocumentoRepository de la app llevado al servidor:
 * mismas reglas (permisos por perfil, sin duplicados, un aprobado no se toca, al corregir vuelve a
 * pendiente, rechazo con motivo) y cada acción queda en la auditoría.
 */
@Service
public class DocumentoService {

    private final DocumentoRepository documentos;
    private final FuncionarioRepository funcionarios;
    private final FuncionarioService funcionarioService;
    private final AlmacenArchivos almacen;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public DocumentoService(DocumentoRepository documentos, FuncionarioRepository funcionarios,
                            FuncionarioService funcionarioService, AlmacenArchivos almacen,
                            AuditoriaService auditoria, Clock reloj) {
        this.documentos = documentos;
        this.funcionarios = funcionarios;
        this.funcionarioService = funcionarioService;
        this.almacen = almacen;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    /** Archivo listo para enviarse al cliente. */
    public record ArchivoDescarga(Resource recurso, String nombre, String tipoMime) {
    }

    // ---------- Leer ----------

    /** Expediente: documentos de un funcionario, más recientes primero. */
    @Transactional(readOnly = true)
    public List<DocumentoDto> listarDeFuncionario(Usuario usuario, Integer funcionarioId) {
        Funcionario funcionario = funcionarioService.obtenerVisible(usuario, funcionarioId);
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.CONSULTA, "Expediente de " + funcionario.getNombre());
        return documentos.buscarDeFuncionario(funcionarioId).stream().map(DocumentoDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public DocumentoDto obtener(Usuario usuario, Integer id) {
        Documento documento = buscar(id);
        if (!usuario.puedeVerExpediente(documento.getFuncionario())) {
            throw denegar(usuario, "Documento #" + id);
        }
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.CONSULTA, "Documento \"" + documento.getTitulo() + "\"");
        return DocumentoDto.desde(documento);
    }

    /** Pendientes de validación. Una jefatura solo ve los de su centro. */
    @Transactional(readOnly = true)
    public List<DocumentoDto> pendientes(Usuario usuario) {
        if (!usuario.getRol().puedeValidar()) {
            throw denegar(usuario, "Documentos pendientes");
        }
        return buscarPendientes(usuario).stream().map(DocumentoDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public int contarPendientes(Usuario usuario) {
        return usuario.getRol().puedeValidar() ? buscarPendientes(usuario).size() : 0;
    }

    /** Trazabilidad de descargas: cada apertura del archivo queda registrada. */
    @Transactional(readOnly = true)
    public ArchivoDescarga descargar(Usuario usuario, Integer id) {
        Documento documento = buscar(id);
        if (!usuario.puedeVerExpediente(documento.getFuncionario())) {
            throw denegar(usuario, "Archivo del documento #" + id);
        }
        if (!documento.tieneArchivo()) {
            throw ApiException.noEncontrado("Este documento no tiene un archivo adjunto en el servidor");
        }
        Resource recurso = almacen.cargar(documento.getArchivoAlmacenado());
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.APERTURA_ARCHIVO,
                "\"" + documento.getTitulo() + "\" (" + documento.getNombreArchivo() + ")");
        return new ArchivoDescarga(recurso, documento.getNombreArchivo(), documento.getTipoMime());
    }

    // ---------- Crear ----------

    @Transactional
    public DocumentoDto crear(Usuario usuario, Integer funcionarioId, String titulo, TipoDocumento tipo,
                              LocalDate fechaVencimiento, MultipartFile archivo) {
        if (!usuario.puedeCargarEn(funcionarioId)) {
            throw denegar(usuario, "Carga en expediente #" + funcionarioId);
        }
        Funcionario funcionario = funcionarios.findById(funcionarioId)
                .orElseThrow(() -> ApiException.noEncontrado("Funcionario no encontrado"));

        Map<String, String> errores = erroresDeDatos(titulo, tipo, fechaVencimiento);
        String errorArchivo = Validaciones.nombreArchivo(archivo == null ? null : archivo.getOriginalFilename());
        if (errorArchivo == null) {
            errorArchivo = Validaciones.tamano(archivo.getSize());
        }
        agregar(errores, "archivo", errorArchivo);
        lanzarSiHayErrores(errores);

        String tituloLimpio = titulo.trim();
        if (hayDuplicado(funcionarioId, tipo, tituloLimpio, 0)) {
            throw ApiException.conflicto("Ya existe un documento igual en este expediente");
        }

        AlmacenArchivos.ArchivoGuardado guardado = almacen.guardar(archivo);
        try {
            Documento documento = new Documento(funcionario, tituloLimpio, tipo, EstadoDocumento.PENDIENTE,
                    guardado.nombreOriginal(), hoy(), usuario.getNombre(), fechaVencimiento);
            documento.asignarArchivo(guardado.nombreOriginal(), guardado.nombreInterno(),
                    guardado.tipoMime(), guardado.tamanoBytes());
            Documento creado = documentos.save(documento);
            auditoria.registrar(usuario.getNombre(), AccionAuditoria.CARGA,
                    "\"" + tituloLimpio + "\" en expediente #" + funcionarioId);
            return DocumentoDto.desde(creado);
        } catch (RuntimeException e) {
            almacen.eliminar(guardado.nombreInterno()); // no dejar archivos huérfanos
            throw e;
        }
    }

    // ---------- Actualizar ----------

    /** Si el documento estaba rechazado, al corregirlo vuelve a quedar pendiente de revisión. */
    @Transactional
    public DocumentoDto editar(Usuario usuario, Integer id, DocumentoEdicionRequest cambios) {
        Documento documento = buscarGestionable(usuario, id, "Edición de documento #" + id);
        if (cambios == null) {
            throw ApiException.solicitudInvalida("Envía los datos del documento");
        }
        lanzarSiHayErrores(erroresDeDatos(cambios.titulo(), cambios.tipo(), cambios.fechaVencimiento()));
        String tituloLimpio = cambios.titulo().trim();
        if (hayDuplicado(documento.getFuncionario().getId(), cambios.tipo(), tituloLimpio, id)) {
            throw ApiException.conflicto("Ya existe un documento igual en este expediente");
        }
        documento.actualizarDatos(tituloLimpio, cambios.tipo(), cambios.fechaVencimiento());
        documento.volverAPendiente();
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.EDICION, "\"" + tituloLimpio + "\"");
        return DocumentoDto.desde(documento);
    }

    @Transactional
    public DocumentoDto reemplazarArchivo(Usuario usuario, Integer id, MultipartFile archivo) {
        Documento documento = buscarGestionable(usuario, id, "Edición de documento #" + id);
        if (archivo == null) {
            throw ApiException.validacion(Map.of("archivo", Validaciones.nombreArchivo(null)));
        }
        String anterior = documento.getArchivoAlmacenado();
        AlmacenArchivos.ArchivoGuardado guardado = almacen.guardar(archivo);
        try {
            documento.asignarArchivo(guardado.nombreOriginal(), guardado.nombreInterno(),
                    guardado.tipoMime(), guardado.tamanoBytes());
            documento.volverAPendiente();
            documentos.saveAndFlush(documento);
        } catch (RuntimeException e) {
            almacen.eliminar(guardado.nombreInterno());
            throw e;
        }
        almacen.eliminar(anterior);
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.EDICION,
                "\"" + documento.getTitulo() + "\": nuevo archivo " + guardado.nombreOriginal());
        return DocumentoDto.desde(documento);
    }

    @Transactional
    public DocumentoDto aprobar(Usuario usuario, Integer id) {
        return cambiarEstado(usuario, id, EstadoDocumento.APROBADO, null, AccionAuditoria.APROBACION);
    }

    @Transactional
    public DocumentoDto rechazar(Usuario usuario, Integer id, String motivo) {
        return cambiarEstado(usuario, id, EstadoDocumento.RECHAZADO, motivo, AccionAuditoria.RECHAZO);
    }

    private DocumentoDto cambiarEstado(Usuario usuario, Integer id, EstadoDocumento estado, String motivo,
                                       AccionAuditoria accion) {
        Documento documento = buscar(id);
        if (!usuario.getRol().puedeValidar() || !usuario.puedeVerExpediente(documento.getFuncionario())) {
            throw denegar(usuario, "Validación de documento #" + id);
        }
        if (documento.getEstado() != EstadoDocumento.PENDIENTE) {
            throw ApiException.conflicto("El documento ya fue revisado");
        }
        String observacion = null;
        if (estado == EstadoDocumento.RECHAZADO) {
            String error = Validaciones.motivoRechazo(motivo);
            if (error != null) {
                throw ApiException.validacion(Map.of("motivo", error));
            }
            observacion = motivo.trim();
        }
        documento.cambiarEstado(estado, observacion);
        auditoria.registrar(usuario.getNombre(), accion, "\"" + documento.getTitulo() + "\"");
        return DocumentoDto.desde(documento);
    }

    // ---------- Eliminar ----------

    @Transactional
    public void eliminar(Usuario usuario, Integer id) {
        Documento documento = buscarGestionable(usuario, id, "Eliminación de documento #" + id);
        String archivo = documento.getArchivoAlmacenado();
        documentos.delete(documento);
        documentos.flush();
        almacen.eliminar(archivo);
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.ELIMINACION, "\"" + documento.getTitulo() + "\"");
    }

    // ---------- Utilidades ----------

    private Documento buscar(Integer id) {
        return documentos.findById(id).orElseThrow(() -> ApiException.noEncontrado("Documento no encontrado"));
    }

    /** Documento que el usuario puede editar o eliminar (no aprobado y de un expediente donde puede cargar). */
    private Documento buscarGestionable(Usuario usuario, Integer id, String recurso) {
        Documento documento = buscar(id);
        if (!usuario.puedeGestionar(documento)) {
            if (documento.getEstado() == EstadoDocumento.APROBADO && usuario.puedeCargarEn(documento.getFuncionario().getId())) {
                auditoria.registrar(usuario.getNombre(), AccionAuditoria.ACCESO_DENEGADO, recurso + " (aprobado)");
                throw ApiException.sinPermiso("Un documento aprobado no se puede editar ni eliminar");
            }
            throw denegar(usuario, recurso);
        }
        return documento;
    }

    private List<Documento> buscarPendientes(Usuario usuario) {
        if (usuario.getRol() == Rol.JEFATURA) {
            if (usuario.getCentroSalud() == null) return List.of();
            return documentos.buscarPorEstadoYCentro(EstadoDocumento.PENDIENTE, usuario.getCentroSalud());
        }
        return documentos.buscarPorEstadoYCentro(EstadoDocumento.PENDIENTE, null);
    }

    private Map<String, String> erroresDeDatos(String titulo, TipoDocumento tipo, LocalDate fechaVencimiento) {
        Map<String, String> errores = new LinkedHashMap<>();
        agregar(errores, "titulo", Validaciones.titulo(titulo));
        agregar(errores, "tipo", Validaciones.tipo(tipo));
        if (tipo != null) {
            agregar(errores, "fechaVencimiento",
                    Validaciones.fechaVencimiento(fechaVencimiento, tipo.requiereVencimiento(), hoy()));
        }
        return errores;
    }

    private static void lanzarSiHayErrores(Map<String, String> errores) {
        if (!errores.isEmpty()) {
            throw ApiException.validacion(errores);
        }
    }

    private static void agregar(Map<String, String> errores, String campo, String error) {
        if (error != null) errores.put(campo, error);
    }

    private boolean hayDuplicado(Integer funcionarioId, TipoDocumento tipo, String titulo, Integer excluirId) {
        return documentos.contarDuplicados(funcionarioId, tipo, titulo, EstadoDocumento.RECHAZADO, excluirId) > 0;
    }

    private ApiException denegar(Usuario usuario, String recurso) {
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.ACCESO_DENEGADO, recurso);
        return ApiException.sinPermiso();
    }

    private LocalDate hoy() {
        return LocalDate.now(reloj);
    }
}
