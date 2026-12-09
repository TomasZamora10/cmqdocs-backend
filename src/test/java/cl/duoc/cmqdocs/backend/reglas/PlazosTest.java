package cl.duoc.cmqdocs.backend.reglas;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Mismos casos que PlazosTest.kt de la app. */
class PlazosTest {

    private static final Set<LocalDate> FERIADOS_2026 = Set.of(
            LocalDate.of(2026, 9, 18),   // Fiestas Patrias (viernes)
            LocalDate.of(2026, 9, 19),   // Glorias del Ejército (sábado)
            LocalDate.of(2026, 12, 8),   // Inmaculada Concepción (martes)
            LocalDate.of(2026, 12, 25)
    );

    @Test
    void viernesMasUnDiaHabilEsLunes() {
        assertThat(Plazos.sumarDiasHabiles(LocalDate.of(2026, 11, 27), 1, Set.of()))
                .isEqualTo(LocalDate.of(2026, 11, 30));
    }

    @Test
    void plazoSaltaFiestasPatrias() {
        assertThat(Plazos.sumarDiasHabiles(LocalDate.of(2026, 9, 17), 1, FERIADOS_2026))
                .isEqualTo(LocalDate.of(2026, 9, 21));
    }

    @Test
    void plazoSaltaFeriado() {
        assertThat(Plazos.sumarDiasHabiles(LocalDate.of(2026, 12, 7), 1, FERIADOS_2026))
                .isEqualTo(LocalDate.of(2026, 12, 9));
    }

    @Test
    void casosDeLaEvidenciaDeLaApp() {
        LocalDate sabado = LocalDate.of(2026, 11, 28);
        assertThat(Plazos.sumarDiasHabiles(sabado, 5, FERIADOS_2026)).isEqualTo(LocalDate.of(2026, 12, 4));
        assertThat(Plazos.sumarDiasHabiles(sabado, 7, FERIADOS_2026)).isEqualTo(LocalDate.of(2026, 12, 9));
    }

    @Test
    void finDeSemanaYFeriadoNoSonHabiles() {
        assertThat(Plazos.esDiaHabil(LocalDate.of(2026, 11, 28), Set.of())).isFalse();
        assertThat(Plazos.esDiaHabil(LocalDate.of(2026, 11, 29), Set.of())).isFalse();
        assertThat(Plazos.esDiaHabil(LocalDate.of(2026, 12, 8), FERIADOS_2026)).isFalse();
        assertThat(Plazos.esDiaHabil(LocalDate.of(2026, 12, 9), FERIADOS_2026)).isTrue();
    }

    @Test
    void plazoCeroNoSePermite() {
        assertThatThrownBy(() -> Plazos.sumarDiasHabiles(LocalDate.of(2026, 1, 5), 0, Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
