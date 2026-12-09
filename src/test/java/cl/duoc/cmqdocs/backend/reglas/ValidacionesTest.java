package cl.duoc.cmqdocs.backend.reglas;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Casos válidos, inválidos y de borde (mismos mensajes que la app). */
class ValidacionesTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);

    @Test
    void tituloBordes() {
        assertThat(Validaciones.titulo("")).isEqualTo("El título es obligatorio");
        assertThat(Validaciones.titulo("ab")).isEqualTo("Usa al menos 3 caracteres");
        assertThat(Validaciones.titulo("  ab  ")).isEqualTo("Usa al menos 3 caracteres");
        assertThat(Validaciones.titulo("abc")).isNull();
        assertThat(Validaciones.titulo("a".repeat(80))).isNull();
        assertThat(Validaciones.titulo("a".repeat(81))).isEqualTo("Usa máximo 80 caracteres");
    }

    @ParameterizedTest
    @ValueSource(strings = {"contrato.pdf", "FOTO.JPG", "scan.jpeg", "imagen.png"})
    void formatosPermitidos(String nombre) {
        assertThat(Validaciones.nombreArchivo(nombre)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"virus.exe", "documento.docx", "sin_extension", "pdf"})
    void formatosNoPermitidos(String nombre) {
        assertThat(Validaciones.nombreArchivo(nombre)).isEqualTo("Formato no permitido. Usa PDF, JPG o PNG");
    }

    @Test
    void archivoObligatorio() {
        assertThat(Validaciones.nombreArchivo(null)).isEqualTo("Adjunta un archivo o captura el documento con la cámara");
    }

    @Test
    void tamanoBordeExactoDeDiezMegas() {
        assertThat(Validaciones.tamano(0)).isEqualTo("El archivo está vacío");
        assertThat(Validaciones.tamano(1)).isNull();
        assertThat(Validaciones.tamano(10L * 1024 * 1024)).isNull();
        assertThat(Validaciones.tamano(10L * 1024 * 1024 + 1)).isEqualTo("El archivo supera los 10 MB");
    }

    @Test
    void fechaDeVencimiento() {
        assertThat(Validaciones.fechaVencimiento(null, true, HOY))
                .isEqualTo("Este tipo de documento requiere fecha de vencimiento");
        assertThat(Validaciones.fechaVencimiento(null, false, HOY)).isNull();
        assertThat(Validaciones.fechaVencimiento(HOY.minusDays(1), true, HOY))
                .isEqualTo("No se pueden cargar documentos ya vencidos");
        assertThat(Validaciones.fechaVencimiento(HOY, true, HOY)).isNull();
    }

    @Test
    void motivoDeRechazo() {
        assertThat(Validaciones.motivoRechazo(" ")).isEqualTo("Indica el motivo para que el funcionario pueda corregirlo");
        assertThat(Validaciones.motivoRechazo("123456789")).isEqualTo("Describe el motivo con al menos 10 caracteres");
        assertThat(Validaciones.motivoRechazo("1234567890")).isNull();
    }

    @Test
    void diasHabilesEntreUnoYSesenta() {
        assertThat(Validaciones.diasHabiles(0)).isNotNull();
        assertThat(Validaciones.diasHabiles(1)).isNull();
        assertThat(Validaciones.diasHabiles(60)).isNull();
        assertThat(Validaciones.diasHabiles(61)).isNotNull();
    }

    @Test
    void tipoMime() {
        assertThat(Validaciones.mimeDe("a.PDF")).isEqualTo("application/pdf");
        assertThat(Validaciones.mimeDe("a.jpeg")).isEqualTo("image/jpeg");
        assertThat(Validaciones.mimeDe("a.png")).isEqualTo("image/png");
        assertThat(Validaciones.mimeDe("a.txt")).isEqualTo("application/octet-stream");
    }
}
