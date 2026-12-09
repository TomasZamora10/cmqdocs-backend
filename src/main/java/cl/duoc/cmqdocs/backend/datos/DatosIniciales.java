package cl.duoc.cmqdocs.backend.datos;

import cl.duoc.cmqdocs.backend.modelo.Documento;
import cl.duoc.cmqdocs.backend.modelo.EstadoDocumento;
import cl.duoc.cmqdocs.backend.modelo.Funcionario;
import cl.duoc.cmqdocs.backend.modelo.Rol;
import cl.duoc.cmqdocs.backend.modelo.TipoContrato;
import cl.duoc.cmqdocs.backend.modelo.TipoDocumento;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.repositorio.DocumentoRepository;
import cl.duoc.cmqdocs.backend.repositorio.FuncionarioRepository;
import cl.duoc.cmqdocs.backend.repositorio.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Carga los MISMOS datos FICTICIOS del FakeApiService y de DatosIniciales.kt de la app,
 * solo si la base está vacía. Contraseña de todas las cuentas: Demo1234.
 * Se desactiva con cmq.datos-demo=false.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    private static final String CLAVE_DEMO = "Demo1234";
    private static final String CESFAM_NORTE = "CESFAM Norte (ficticio)";
    private static final String CECOSF_SUR = "CECOSF Sur (ficticio)";

    private final UsuarioRepository usuarios;
    private final FuncionarioRepository funcionarios;
    private final DocumentoRepository documentos;
    private final PasswordEncoder passwordEncoder;
    private final Clock reloj;
    private final boolean habilitado;

    public DatosIniciales(UsuarioRepository usuarios, FuncionarioRepository funcionarios,
                          DocumentoRepository documentos, PasswordEncoder passwordEncoder, Clock reloj,
                          @Value("${cmq.datos-demo:true}") boolean habilitado) {
        this.usuarios = usuarios;
        this.funcionarios = funcionarios;
        this.documentos = documentos;
        this.passwordEncoder = passwordEncoder;
        this.reloj = reloj;
        this.habilitado = habilitado;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!habilitado || usuarios.count() > 0) {
            return;
        }

        Funcionario ana = new Funcionario("11.111.111-1", "Ana Pérez (ficticio)", "Enfermera clínica", "Enfermería",
                CESFAM_NORTE, TipoContrato.PLANTA, LocalDate.of(2019, 3, 1), true);
        Funcionario luis = new Funcionario("22.222.222-2", "Luis Vega (ficticio)", "Médico general", "Medicina",
                CESFAM_NORTE, TipoContrato.PLAZO_FIJO, LocalDate.of(2022, 7, 15), true);
        Funcionario maria = new Funcionario("33.333.333-3", "María Torres (ficticio)", "TENS", "Técnico en enfermería",
                CECOSF_SUR, TipoContrato.PLANTA, LocalDate.of(2017, 1, 10), true);
        Funcionario pedro = new Funcionario("44.444.444-4", "Pedro Lagos (ficticio)", "Kinesiólogo", "Kinesiología",
                CECOSF_SUR, TipoContrato.HONORARIOS, LocalDate.of(2024, 4, 2), true);
        Funcionario sofia = new Funcionario("55.555.555-5", "Sofía Reyes (ficticio)", "Administrativa SOME", "Administración",
                CESFAM_NORTE, TipoContrato.PLAZO_FIJO, LocalDate.of(2021, 9, 20), false);
        funcionarios.saveAll(List.of(ana, luis, maria, pedro, sofia));

        String hash = passwordEncoder.encode(CLAVE_DEMO);
        usuarios.saveAll(List.of(
                new Usuario("Ana Pérez (ficticio)", "funcionario@demo.test", hash, Rol.FUNCIONARIO, ana.getId(), CESFAM_NORTE),
                new Usuario("Bruno Soto (ficticio)", "administrativo@demo.test", hash, Rol.ADMINISTRATIVO, null, null),
                new Usuario("Carla Díaz (ficticio)", "jefatura@demo.test", hash, Rol.JEFATURA, null, CESFAM_NORTE),
                new Usuario("Diego Rojas (ficticio)", "rrhh@demo.test", hash, Rol.RRHH, null, null),
                new Usuario("Elena Muñoz (ficticio)", "ti@demo.test", hash, Rol.ADMIN_TI, null, null)
        ));

        LocalDate hoy = LocalDate.now(reloj);
        Documento permiso = new Documento(luis, "Permiso administrativo", TipoDocumento.PERMISO, EstadoDocumento.RECHAZADO,
                "permiso.jpg", hoy.minusDays(30), "Luis Vega (ficticio)", hoy.plusDays(10));
        permiso.cambiarEstado(EstadoDocumento.RECHAZADO, "Falta firma de la jefatura directa");

        documentos.saveAll(List.of(
                new Documento(ana, "Contrato indefinido 2019", TipoDocumento.CONTRATO, EstadoDocumento.APROBADO,
                        "contrato_2019.pdf", LocalDate.of(2019, 3, 1), "Bruno Soto (ficticio)", null),
                new Documento(ana, "Certificado IAAS", TipoDocumento.CERTIFICADO, EstadoDocumento.APROBADO,
                        "iaas.pdf", LocalDate.of(2024, 5, 10), "Ana Pérez (ficticio)", hoy.plusDays(20)),
                new Documento(ana, "Curso RCP básico", TipoDocumento.CAPACITACION, EstadoDocumento.PENDIENTE,
                        "rcp.pdf", hoy.minusDays(2), "Ana Pérez (ficticio)", null),
                new Documento(luis, "Anexo de jornada", TipoDocumento.ANEXO, EstadoDocumento.PENDIENTE,
                        "anexo_jornada.pdf", hoy.minusDays(1), "Bruno Soto (ficticio)", null),
                permiso,
                new Documento(maria, "Decreto de nombramiento", TipoDocumento.DECRETO, EstadoDocumento.APROBADO,
                        "decreto.pdf", LocalDate.of(2017, 1, 10), "Diego Rojas (ficticio)", null),
                new Documento(pedro, "Certificado de título", TipoDocumento.CERTIFICADO, EstadoDocumento.PENDIENTE,
                        "titulo.pdf", hoy, "Bruno Soto (ficticio)", hoy.plusYears(1))
        ));

        log.info("Datos de demostración cargados: 5 cuentas (clave {}), 5 funcionarios y 7 documentos.", CLAVE_DEMO);
    }
}
