package cl.duoc.cmqdocs.backend.reglas;

import cl.duoc.cmqdocs.backend.dto.AvisoDto;
import cl.duoc.cmqdocs.backend.dto.AvisoDto.TipoAviso;
import cl.duoc.cmqdocs.backend.modelo.Documento;
import cl.duoc.cmqdocs.backend.modelo.EstadoDocumento;
import cl.duoc.cmqdocs.backend.modelo.Funcionario;
import cl.duoc.cmqdocs.backend.modelo.TipoContrato;
import cl.duoc.cmqdocs.backend.modelo.TipoDocumento;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AvisosTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);
    private static final Funcionario ANA = new Funcionario("11.111.111-1", "Ana", "Enfermera", "Enfermería",
            "CESFAM Norte", TipoContrato.PLANTA, LocalDate.of(2019, 3, 1), true);

    private static Documento documento(String titulo, EstadoDocumento estado, LocalDate vence) {
        return new Documento(ANA, titulo, TipoDocumento.CERTIFICADO, estado, "a.pdf", HOY, "Ana", vence);
    }

    @Test
    void rechazadoGeneraAvisoConElMotivo() {
        Documento d = documento("Permiso", EstadoDocumento.RECHAZADO, HOY.plusDays(5));
        d.cambiarEstado(EstadoDocumento.RECHAZADO, "Falta firma");

        List<AvisoDto> avisos = Avisos.deDocumentos(List.of(d), HOY);

        // Un rechazado no genera además el aviso de "por vencer".
        assertThat(avisos).hasSize(1);
        assertThat(avisos.get(0).tipo()).isEqualTo(TipoAviso.RECHAZADO);
        assertThat(avisos.get(0).mensaje()).contains("Falta firma");
    }

    @Test
    void vencidoAyer() {
        List<AvisoDto> avisos = Avisos.deDocumentos(List.of(documento("IAAS", EstadoDocumento.APROBADO, HOY.minusDays(1))), HOY);
        assertThat(avisos).extracting(AvisoDto::tipo).containsExactly(TipoAviso.VENCIDO);
        assertThat(avisos.get(0).mensaje()).isEqualTo("\"IAAS\" venció el 08/12/2026.");
    }

    @Test
    void bordesDeCeroYTreintaDias() {
        assertThat(Avisos.textoPlazo(documento("A", EstadoDocumento.APROBADO, HOY), HOY)).isEqualTo("vence hoy");
        assertThat(Avisos.textoPlazo(documento("A", EstadoDocumento.APROBADO, HOY.plusDays(1)), HOY)).isEqualTo("vence mañana");

        List<AvisoDto> treinta = Avisos.deDocumentos(List.of(documento("A", EstadoDocumento.APROBADO, HOY.plusDays(30))), HOY);
        List<AvisoDto> treintaYUno = Avisos.deDocumentos(List.of(documento("A", EstadoDocumento.APROBADO, HOY.plusDays(31))), HOY);
        assertThat(treinta).extracting(AvisoDto::tipo).containsExactly(TipoAviso.POR_VENCER);
        assertThat(treintaYUno).isEmpty();
    }

    @Test
    void ordenPorUrgencia() {
        Documento rechazado = documento("R", EstadoDocumento.RECHAZADO, null);
        Documento vencido = documento("V", EstadoDocumento.APROBADO, HOY.minusDays(3));
        Documento lejano = documento("L", EstadoDocumento.APROBADO, HOY.plusDays(20));
        Documento cercano = documento("C", EstadoDocumento.PENDIENTE, HOY.plusDays(2));

        List<AvisoDto> avisos = Avisos.deDocumentos(List.of(lejano, vencido, cercano, rechazado), HOY);

        assertThat(avisos).extracting(AvisoDto::tipo).containsExactly(
                TipoAviso.RECHAZADO, TipoAviso.VENCIDO, TipoAviso.POR_VENCER, TipoAviso.POR_VENCER);
        assertThat(avisos.get(2).mensaje()).startsWith("\"C\"");
    }

    @Test
    void pendientesDeValidacion() {
        assertThat(Avisos.dePendientes(0)).isNull();
        assertThat(Avisos.dePendientes(1).mensaje()).isEqualTo("Hay 1 documento esperando tu revisión.");
        assertThat(Avisos.dePendientes(3).mensaje()).isEqualTo("Hay 3 documentos esperando tu revisión.");
    }
}
