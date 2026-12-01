package pa.edu.utp.titulos_universitarios;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
import pa.edu.utp.titulos_universitarios.repository.GraduadoRepository;

/**
 * T-3.5.2 (HU-3.5): la API /api/verificar/{codigo} responde JSON sin sesion,
 * da 200 solo para un titulo APROBADO y 404 en cualquier otro caso, lleva los
 * encabezados pedidos y dice lo mismo que la pagina /verificar/{codigo}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VerificacionApiIntegracionTest {

    private static final String CODIGO_APROBADO = "aaaaaaaa-1111-4111-8111-111111111111";
    private static final String CODIGO_PENDIENTE = "bbbbbbbb-2222-4222-8222-222222222222";
    private static final String CODIGO_RECHAZADO = "cccccccc-3333-4333-8333-333333333333";
    private static final String CODIGO_INEXISTENTE = "dddddddd-4444-4444-8444-444444444444";

    private static final String NO_ENCONTRADO =
            "{\"valido\":false,\"mensaje\":\"No encontrado · Not found\"}";

    private static final String REVISOR = "aprobador.secreto";
    private static final String DOCUMENTO = "8-901-901";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TituloRepository tituloRepository;

    @Autowired
    private GraduadoRepository graduadoRepository;

    @BeforeEach
    void prepararTitulos() {
        if (tituloRepository.findByIdentificador(CODIGO_APROBADO).isEmpty()) {
            guardar(DOCUMENTO, EstadoTitulo.APROBADO, CODIGO_APROBADO);
            guardar("8-902-902", EstadoTitulo.PENDIENTE, CODIGO_PENDIENTE);
            guardar("8-903-903", EstadoTitulo.RECHAZADO, CODIGO_RECHAZADO);
        }
    }

    private void guardar(String documento, EstadoTitulo estado, String identificador) {
        Graduado graduado = graduadoRepository.save(
                new Graduado(TipoDocumento.CEDULA, documento, "Graduado Api " + estado));
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Graduado Api " + estado);
        titulo.setNombreTitulo("Licenciatura en Ingenieria de Software");
        titulo.setFechaRegistro(LocalDate.of(2026, 10, 1));
        titulo.setEstado(estado);
        titulo.setIdentificador(identificador);
        titulo.setGraduado(graduado);
        if (estado == EstadoTitulo.APROBADO) {
            titulo.setFechaRevision(LocalDateTime.of(2026, 10, 10, 9, 0));
            titulo.setRevisadoPor(REVISOR);
        }
        tituloRepository.save(titulo);
    }

    // CA1: sin sesion, un titulo APROBADO da 200 con los datos en JSON.
    @Test
    void tituloAprobado_da200ConJsonSinSesion() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_APROBADO))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.graduado").value("Graduado Api APROBADO"))
                .andExpect(jsonPath("$.tipoDocumento").exists())
                .andExpect(jsonPath("$.titulo").value("Licenciatura en Ingenieria de Software"))
                .andExpect(jsonPath("$.institucion").value("Universidad Tecnológica de Panamá"))
                .andExpect(jsonPath("$.fechaEmision").value("2026-10-10"))
                .andExpect(jsonPath("$.codigo").value(CODIGO_APROBADO))
                .andExpect(jsonPath("$.fechaConsulta").value(
                        matchesPattern("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}-05:00")));
    }

    // CA1: el codigo se acepta con espacios y mayusculas, igual que la pagina.
    @Test
    void codigoEnMayusculas_seNormalizaYDa200() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_APROBADO.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(CODIGO_APROBADO));
    }

    // CA2: documento enmascarado; no aparecen el documento completo, quien aprobo ni el id.
    @Test
    void respuesta_enmascaraElDocumentoYNoRevelaDatosInternos() throws Exception {
        String cuerpo = mockMvc.perform(get("/api/verificar/{c}", CODIGO_APROBADO))
                .andReturn().getResponse().getContentAsString();

        org.junit.jupiter.api.Assertions.assertTrue(cuerpo.contains("\u2022-\u2022\u2022\u2022-\u202201"),
                "debe mostrar el documento enmascarado: " + cuerpo);
        org.junit.jupiter.api.Assertions.assertFalse(cuerpo.contains(DOCUMENTO),
                "el documento completo no debe aparecer");
        org.junit.jupiter.api.Assertions.assertFalse(cuerpo.contains(REVISOR),
                "quien aprobo no debe aparecer");
        org.junit.jupiter.api.Assertions.assertFalse(cuerpo.contains("\"id\""),
                "el id interno no debe aparecer");
    }

    // CA3: codigo inexistente, pendiente, rechazado o con formato invalido: 404 igual.
    @Test
    void codigoInexistente_da404ConMensaje() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_INEXISTENTE))
                .andExpect(status().isNotFound())
                .andExpect(content().json(NO_ENCONTRADO, true));
    }

    @Test
    void tituloPendiente_da404ConElMismoMensaje() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_PENDIENTE))
                .andExpect(status().isNotFound())
                .andExpect(content().json(NO_ENCONTRADO, true));
    }

    @Test
    void tituloRechazado_da404ConElMismoMensaje() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_RECHAZADO))
                .andExpect(status().isNotFound())
                .andExpect(content().json(NO_ENCONTRADO, true));
    }

    @Test
    void codigoConFormatoInvalido_da404SinRepetirElCodigo() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", "CODIGO-FALSO"))
                .andExpect(status().isNotFound())
                .andExpect(content().json(NO_ENCONTRADO, true))
                .andExpect(content().string(not(containsString("CODIGO-FALSO"))));
    }

    // CA4: no se guarda en cache ni se indexa, tambien en el 404.
    @Test
    void encabezados_noStoreYNoindex_enLas200YLas404() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_APROBADO))
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(header().string("X-Robots-Tag", "noindex"));
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_INEXISTENTE))
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(header().string("X-Robots-Tag", "noindex"));
    }

    // CA4: solo GET.
    @Test
    void soloAceptaGet_otroMetodoDa405() throws Exception {
        mockMvc.perform(post("/api/verificar/{c}", CODIGO_APROBADO).with(csrf()))
                .andExpect(status().isMethodNotAllowed());
    }

    // CA4: no habilita CORS.
    @Test
    void noHabilitaCors() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_APROBADO)
                        .header("Origin", "https://otro-sistema.example"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    // CA5: sin sesion no redirige al inicio de sesion, y /titulos sigue pidiendola.
    @Test
    void sinSesion_laApiNoRedirige_yTitulosSiPideSesion() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO_APROBADO))
                .andExpect(status().isOk());
        mockMvc.perform(get("/titulos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    // CA6: para un mismo titulo, la API y la pagina muestran los mismos datos.
    @Test
    void apiYPagina_muestranLosMismosDatos() throws Exception {
        String api = mockMvc.perform(get("/api/verificar/{c}", CODIGO_APROBADO))
                .andReturn().getResponse().getContentAsString();
        String pagina = mockMvc.perform(get("/verificar/{c}", CODIGO_APROBADO))
                .andReturn().getResponse().getContentAsString();

        for (String dato : new String[] {
                "Graduado Api APROBADO",
                "Licenciatura en Ingenieria de Software",
                "•-•••-•01",
                CODIGO_APROBADO}) {
            org.junit.jupiter.api.Assertions.assertTrue(api.contains(dato), "API sin: " + dato);
            org.junit.jupiter.api.Assertions.assertTrue(pagina.contains(dato), "pagina sin: " + dato);
        }
    }
}
