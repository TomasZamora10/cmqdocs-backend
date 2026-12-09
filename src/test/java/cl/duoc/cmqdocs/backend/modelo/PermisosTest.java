package cl.duoc.cmqdocs.backend.modelo;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Qué puede hacer cada perfil (mismas reglas que PermisosTest.kt de la app). */
class PermisosTest {

    private static Funcionario funcionario(int id, String centro) {
        Funcionario f = new Funcionario(id + "-K", "F" + id, "Cargo", "Profesión", centro,
                TipoContrato.PLANTA, LocalDate.of(2020, 1, 1), true);
        ReflectionTestUtils.setField(f, "id", id);
        return f;
    }

    private static Usuario usuario(Rol rol, Integer funcionarioId, String centro) {
        return new Usuario("U", "u@demo.test", "hash", rol, funcionarioId, centro);
    }

    private static final Funcionario ANA_NORTE = funcionario(1, "Norte");
    private static final Funcionario MARIA_SUR = funcionario(3, "Sur");

    @Test
    void funcionarioSoloVeSuExpediente() {
        Usuario ana = usuario(Rol.FUNCIONARIO, 1, "Norte");
        assertThat(ana.puedeVerExpediente(ANA_NORTE)).isTrue();
        assertThat(ana.puedeVerExpediente(MARIA_SUR)).isFalse();
        assertThat(ana.puedeCargarEn(1)).isTrue();
        assertThat(ana.puedeCargarEn(3)).isFalse();
        assertThat(Rol.FUNCIONARIO.puedeVerFuncionarios()).isFalse();
    }

    @Test
    void jefaturaSoloVeSuCentroYValida() {
        Usuario jefa = usuario(Rol.JEFATURA, null, "Norte");
        assertThat(jefa.puedeVerExpediente(ANA_NORTE)).isTrue();
        assertThat(jefa.puedeVerExpediente(MARIA_SUR)).isFalse();
        assertThat(jefa.puedeCargarEn(1)).isFalse();
        assertThat(Rol.JEFATURA.puedeValidar()).isTrue();
    }

    @Test
    void rrhhVeTodoCargaYValida() {
        Usuario rrhh = usuario(Rol.RRHH, null, null);
        assertThat(rrhh.puedeVerExpediente(MARIA_SUR)).isTrue();
        assertThat(rrhh.puedeCargarEn(3)).isTrue();
        assertThat(Rol.RRHH.puedeValidar()).isTrue();
    }

    @Test
    void administrativoCargaPeroNoValida() {
        Usuario admin = usuario(Rol.ADMINISTRATIVO, null, null);
        assertThat(admin.puedeCargarEn(3)).isTrue();
        assertThat(Rol.ADMINISTRATIVO.puedeValidar()).isFalse();
    }

    @Test
    void tiSoloVeAuditoria() {
        Usuario ti = usuario(Rol.ADMIN_TI, null, null);
        assertThat(ti.puedeVerExpediente(ANA_NORTE)).isFalse();
        assertThat(ti.puedeCargarEn(1)).isFalse();
        assertThat(Rol.ADMIN_TI.puedeVerAuditoria()).isTrue();
        assertThat(Rol.RRHH.puedeVerAuditoria()).isFalse();
    }

    @Test
    void unDocumentoAprobadoNoSeGestiona() {
        Usuario rrhh = usuario(Rol.RRHH, null, null);
        Documento aprobado = new Documento(MARIA_SUR, "Decreto", TipoDocumento.DECRETO, EstadoDocumento.APROBADO,
                "d.pdf", LocalDate.of(2026, 1, 1), "RRHH", null);
        Documento pendiente = new Documento(MARIA_SUR, "Decreto 2", TipoDocumento.DECRETO, EstadoDocumento.PENDIENTE,
                "d.pdf", LocalDate.of(2026, 1, 1), "RRHH", null);
        assertThat(rrhh.puedeGestionar(aprobado)).isFalse();
        assertThat(rrhh.puedeGestionar(pendiente)).isTrue();
    }

    @Test
    void bloqueoTrasCincoIntentos() {
        Usuario u = usuario(Rol.RRHH, null, null);
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 9, 10, 0);
        for (int i = 0; i < 4; i++) {
            u.registrarIntentoFallido(5, ahora.plusMinutes(15));
        }
        assertThat(u.estaBloqueado(ahora)).isFalse();
        u.registrarIntentoFallido(5, ahora.plusMinutes(15));
        assertThat(u.estaBloqueado(ahora)).isTrue();
        assertThat(u.estaBloqueado(ahora.plusMinutes(16))).isFalse();
    }
}
