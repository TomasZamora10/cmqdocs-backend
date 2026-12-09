package cl.duoc.cmqdocs.backend.servicio;

import cl.duoc.cmqdocs.backend.dto.FuncionarioDto;
import cl.duoc.cmqdocs.backend.excepcion.ApiException;
import cl.duoc.cmqdocs.backend.modelo.AccionAuditoria;
import cl.duoc.cmqdocs.backend.modelo.Funcionario;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.repositorio.FuncionarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Mismo comportamiento que getFuncionarios / getFuncionario del FakeApiService de la app. */
@Service
public class FuncionarioService {

    private final FuncionarioRepository repositorio;
    private final AuditoriaService auditoria;

    public FuncionarioService(FuncionarioRepository repositorio, AuditoriaService auditoria) {
        this.repositorio = repositorio;
        this.auditoria = auditoria;
    }

    /**
     * Solo para perfiles que consultan expedientes de otros (administrativo, jefatura, RRHH).
     * Cada perfil recibe únicamente los funcionarios que puede ver (jefatura: solo su centro).
     *
     * @param busqueda texto opcional: filtra por nombre, RUT o cargo
     */
    @Transactional(readOnly = true)
    public List<FuncionarioDto> listar(Usuario usuario, String busqueda) {
        if (!usuario.getRol().puedeVerFuncionarios()) {
            throw denegar(usuario, "Listado de funcionarios");
        }
        String filtro = normalizar(busqueda);
        return repositorio.findAllByOrderByNombreAsc().stream()
                .filter(usuario::puedeVerExpediente)
                .filter(f -> filtro.isEmpty() || coincide(f, filtro))
                .map(FuncionarioDto::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public FuncionarioDto obtener(Usuario usuario, Integer id) {
        return FuncionarioDto.desde(obtenerVisible(usuario, id));
    }

    /** Busca el funcionario y verifica que el usuario pueda ver su expediente (404 / 403). */
    public Funcionario obtenerVisible(Usuario usuario, Integer id) {
        Funcionario funcionario = repositorio.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Funcionario no encontrado"));
        if (!usuario.puedeVerExpediente(funcionario)) {
            throw denegar(usuario, "Expediente #" + id);
        }
        return funcionario;
    }

    private ApiException denegar(Usuario usuario, String recurso) {
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.ACCESO_DENEGADO, recurso);
        return ApiException.sinPermiso("No tienes permiso para acceder a este recurso");
    }

    private static boolean coincide(Funcionario f, String filtro) {
        String rutBuscado = soloRut(filtro);
        return normalizar(f.getNombre()).contains(filtro)
                || normalizar(f.getCargo()).contains(filtro)
                || (!rutBuscado.isEmpty() && soloRut(f.getRut()).contains(rutBuscado));
    }

    private static String normalizar(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
    }

    /** "11.111.111-1" -> "111111111": permite buscar el RUT con o sin puntos y guion. */
    private static String soloRut(String texto) {
        return texto.replaceAll("[^0-9kK]", "").toLowerCase(Locale.ROOT);
    }
}
