package cl.duoc.cmqdocs.backend;

import cl.duoc.cmqdocs.backend.dto.FeriadoDto;
import cl.duoc.cmqdocs.backend.servicio.FeriadosClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba la API completa (controlador -> servicio -> JPA -> H2 en memoria) con los datos de demostración.
 * La API de feriados se reemplaza por un mock de Mockito: la prueba no usa Internet.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegracionTest {

    private static final String AUTH = "Authorization";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private FeriadosClient feriadosClient;

    // ---------- Utilidades ----------

    private String login(String correo) throws Exception {
        String respuesta = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"clave\":\"Demo1234\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return "Bearer " + json.readTree(respuesta).get("token").asText();
    }

    private static MockMultipartFile pdf(String nombre) {
        return new MockMultipartFile("archivo", nombre, "application/pdf",
                "%PDF-1.4 documento de prueba".getBytes(StandardCharsets.UTF_8));
    }

    // ---------- Autenticación ----------

    @Test
    void loginCorrectoEntregaTokenYUsuarioConElFormatoDeLaApp() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"  RRHH@demo.test \",\"clave\":\"Demo1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.correo").value("rrhh@demo.test"))
                .andExpect(jsonPath("$.usuario.rol").value("RRHH"))
                .andExpect(jsonPath("$.usuario.claveHash").doesNotExist());
    }

    @Test
    void claveIncorrectaResponde401ConMensajeGenerico() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"jefatura@demo.test\",\"clave\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));
    }

    @Test
    void cincoIntentosFallidosBloqueanLaCuenta() throws Exception {
        // Solo esta prueba usa la cuenta administrativo@demo.test.
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"correo\":\"administrativo@demo.test\",\"clave\":\"mala-" + i + "\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"administrativo@demo.test\",\"clave\":\"Demo1234\"}"))
                .andExpect(status().isLocked());
    }

    @Test
    void sinTokenOTokenInventadoResponde401() throws Exception {
        mvc.perform(get("/api/funcionarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/funcionarios").header(AUTH, "Bearer inventado")).andExpect(status().isUnauthorized());
    }

    @Test
    void despuesDelLogoutElTokenYaNoSirve() throws Exception {
        String token = login("funcionario@demo.test");
        mvc.perform(post("/api/auth/logout").param("motivo", "Cierre automático por inactividad (5 min)").header(AUTH, token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/yo").header(AUTH, token)).andExpect(status().isUnauthorized());
    }

    // ---------- Funcionarios y permisos ----------

    @Test
    void funcionarioSoloAccedeASuExpediente() throws Exception {
        String ana = login("funcionario@demo.test");
        mvc.perform(get("/api/funcionarios").header(AUTH, ana)).andExpect(status().isForbidden());
        mvc.perform(get("/api/funcionarios/1").header(AUTH, ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rut").value("11.111.111-1"))
                .andExpect(jsonPath("$.tipoContrato").value("PLANTA"))
                .andExpect(jsonPath("$.fechaIngreso").value("2019-03-01"));
        mvc.perform(get("/api/funcionarios/2").header(AUTH, ana)).andExpect(status().isForbidden());
    }

    @Test
    void jefaturaSoloVeFuncionariosDeSuCentro() throws Exception {
        String jefatura = login("jefatura@demo.test");
        mvc.perform(get("/api/funcionarios").header(AUTH, jefatura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].centroSalud", everyItem(is("CESFAM Norte (ficticio)"))));
        mvc.perform(get("/api/documentos/pendientes").header(AUTH, jefatura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].funcionarioId", everyItem(anyOf(is(1), is(2), is(5)))));
    }

    @Test
    void busquedaDeFuncionariosPorRut() throws Exception {
        String rrhh = login("rrhh@demo.test");
        mvc.perform(get("/api/funcionarios").param("q", "33333333").header(AUTH, rrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombre").value("María Torres (ficticio)"));
    }

    // ---------- Documentos ----------

    @Test
    void flujoCompletoDeUnDocumento() throws Exception {
        String rrhh = login("rrhh@demo.test");
        String vence = LocalDate.now().plusMonths(6).toString();

        // Carga (RRHH puede cargar en cualquier expediente)
        String creado = mvc.perform(multipart("/api/funcionarios/3/documentos")
                        .file(pdf("vacunas.pdf"))
                        .param("titulo", "Certificado de vacunas")
                        .param("tipo", "CERTIFICADO")
                        .param("fechaVencimiento", vence)
                        .header(AUTH, rrhh))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.tieneArchivo").value(true))
                .andExpect(jsonPath("$.cargadoPor").value("Diego Rojas (ficticio)"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        int id = json.readTree(creado).get("id").asInt();

        // Mismo tipo y título en el mismo expediente: 409
        mvc.perform(multipart("/api/funcionarios/3/documentos")
                        .file(pdf("otra.pdf"))
                        .param("titulo", "certificado DE VACUNAS")
                        .param("tipo", "CERTIFICADO")
                        .param("fechaVencimiento", vence)
                        .header(AUTH, rrhh))
                .andExpect(status().isConflict());

        // Descarga
        mvc.perform(get("/api/documentos/" + id + "/archivo").header(AUTH, rrhh))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));

        // La jefatura de CESFAM Norte no valida documentos de CECOSF Sur
        String jefatura = login("jefatura@demo.test");
        mvc.perform(post("/api/documentos/" + id + "/aprobar").header(AUTH, jefatura))
                .andExpect(status().isForbidden());

        // Rechazo: motivo corto -> 400; motivo válido -> RECHAZADO
        mvc.perform(post("/api/documentos/" + id + "/rechazar").header(AUTH, rrhh)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"corto\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.motivo").exists());
        mvc.perform(post("/api/documentos/" + id + "/rechazar").header(AUTH, rrhh)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Falta la firma del médico\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"));

        // Corregir: vuelve a PENDIENTE y se borra la observación
        mvc.perform(put("/api/documentos/" + id).header(AUTH, rrhh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Certificado de vacunas 2026\",\"tipo\":\"CERTIFICADO\",\"fechaVencimiento\":\"" + vence + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.observacion").doesNotExist());

        // Aprobar y luego intentar eliminar: un aprobado no se toca
        mvc.perform(post("/api/documentos/" + id + "/aprobar").header(AUTH, rrhh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"));
        mvc.perform(post("/api/documentos/" + id + "/aprobar").header(AUTH, rrhh))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/documentos/" + id).header(AUTH, rrhh))
                .andExpect(status().isForbidden());
    }

    @Test
    void validacionesDeLaCarga() throws Exception {
        String rrhh = login("rrhh@demo.test");

        // Certificado sin vencimiento y título muy corto
        mvc.perform(multipart("/api/funcionarios/4/documentos")
                        .file(pdf("titulo.pdf"))
                        .param("titulo", "ab")
                        .param("tipo", "CERTIFICADO")
                        .header(AUTH, rrhh))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.titulo").value("Usa al menos 3 caracteres"))
                .andExpect(jsonPath("$.errores.fechaVencimiento").value("Este tipo de documento requiere fecha de vencimiento"));

        // Un archivo .png que en realidad es un PDF
        MockMultipartFile falso = new MockMultipartFile("archivo", "foto.png", "image/png",
                "%PDF-1.4 no soy una imagen".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/funcionarios/4/documentos")
                        .file(falso)
                        .param("titulo", "Foto de credencial")
                        .param("tipo", "OTRO")
                        .header(AUTH, rrhh))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.archivo").exists());

        // Formato no permitido
        MockMultipartFile exe = new MockMultipartFile("archivo", "programa.exe", "application/octet-stream", new byte[]{1, 2, 3});
        mvc.perform(multipart("/api/funcionarios/4/documentos")
                        .file(exe)
                        .param("titulo", "Programa")
                        .param("tipo", "OTRO")
                        .header(AUTH, rrhh))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.archivo").value("Formato no permitido. Usa PDF, JPG o PNG"));
    }

    @Test
    void funcionarioNoCargaEnExpedienteAjenoYTiNoVeExpedientes() throws Exception {
        String ana = login("funcionario@demo.test");
        mvc.perform(multipart("/api/funcionarios/2/documentos")
                        .file(pdf("x.pdf"))
                        .param("titulo", "Documento ajeno")
                        .param("tipo", "OTRO")
                        .header(AUTH, ana))
                .andExpect(status().isForbidden());

        String ti = login("ti@demo.test");
        mvc.perform(get("/api/funcionarios/1/documentos").header(AUTH, ti)).andExpect(status().isForbidden());
        mvc.perform(get("/api/documentos/pendientes").header(AUTH, ana)).andExpect(status().isForbidden());
    }

    // ---------- Auditoría y avisos ----------

    @Test
    void auditoriaSoloParaTiYRegistraLosAccesosDenegados() throws Exception {
        String rrhh = login("rrhh@demo.test");
        mvc.perform(get("/api/auditoria").header(AUTH, rrhh)).andExpect(status().isForbidden());

        String ti = login("ti@demo.test");
        mvc.perform(get("/api/auditoria").param("accion", "ACCESO_DENEGADO").header(AUTH, ti))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[*].detalle", hasItem("Registro de auditoría")));
    }

    @Test
    void avisosDelFuncionarioIncluyenElCertificadoPorVencer() throws Exception {
        String ana = login("funcionario@demo.test");
        mvc.perform(get("/api/avisos").header(AUTH, ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipo", hasItem("POR_VENCER")));
    }

    // ---------- Feriados y plazos (API externa simulada) ----------

    @Test
    void plazoUsaLosFeriadosNacionalesDeLaApi() throws Exception {
        when(feriadosClient.obtener(2026)).thenReturn(List.of(
                new FeriadoDto("2026-12-08", "Inmaculada Concepción", true),
                new FeriadoDto("2026-09-18", "Fiestas Patrias", true),
                new FeriadoDto("2026-12-01", "Feriado solo regional", false)));
        String ana = login("funcionario@demo.test");

        mvc.perform(get("/api/plazos").param("desde", "2026-11-28").param("dias", "7").header(AUTH, ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vence").value("2026-12-09"))
                .andExpect(jsonPath("$.feriadosEnElPeriodo", hasSize(1)));

        mvc.perform(get("/api/feriados/2026").header(AUTH, ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].date").value("2026-09-18"));

        mvc.perform(get("/api/plazos").param("desde", "2026-11-28").param("dias", "0").header(AUTH, ana))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Usa un plazo entre 1 y 60 días hábiles"));
    }

    @Test
    void feriadosSinConexionResponde503() throws Exception {
        when(feriadosClient.obtener(2030)).thenThrow(new ResourceAccessException("Sin conexión"));
        String ana = login("funcionario@demo.test");
        mvc.perform(get("/api/feriados/2030").header(AUTH, ana))
                .andExpect(status().isServiceUnavailable());
    }
}
