package pa.edu.utp.titulos_universitarios;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
 * T-3.2.3 (HU-3.2, CA5): la verificacion publica (pagina y API) muestra
 * Revocado y Sustituido sin sesion, con los datos minimos y la fecha del
 * cambio, y nunca el motivo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VerificacionRevocadoIntegracionTest {

    private static final String CODIGO_REVOCADO = "eeeeeeee-5555-4555-8555-555555555555";
    private static final String CODIGO_SUSTITUIDO = "ffffffff-6666-4666-8666-666666666666";
    private static final String MOTIVO = "Motivo interno muy confidencial";
    private static final String DOCUMENTO = "8-777-4321";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TituloRepository tituloRepository;
    @Autowired
    private GraduadoRepository graduadoRepository;

    @BeforeEach
    void preparar() {
        if (tituloRepository.findByIdentificador(CODIGO_REVOCADO).isEmpty()) {
            guardar("8-777-4321", EstadoTitulo.REVOCADO, CODIGO_REVOCADO);
            guardar("8-888-8765", EstadoTitulo.SUSTITUIDO, CODIGO_SUSTITUIDO);
        }
    }

    private void guardar(String documento, EstadoTitulo estado, String codigo) {
        Graduado graduado = graduadoRepository.save(
                new Graduado(TipoDocumento.CEDULA, documento, "Graduada Estado"));
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Graduada Estado");
        titulo.setNombreTitulo("Licenciatura en Ingenieria de Software");
        titulo.setFechaRegistro(LocalDate.of(2026, 10, 1));
        titulo.setEstado(estado);
        titulo.setIdentificador(codigo);
        titulo.setGraduado(graduado);
        titulo.setRevisadoPor("aprobador.interno");
        titulo.setFechaRevision(LocalDateTime.of(2026, 10, 10, 9, 0));
        // Huella que NO coincide: el estado se muestra antes que la comprobacion de huella.
        titulo.setHuellaIntegridad("0".repeat(64));
        titulo.setCambioEstadoPor("aprobador.interno");
        titulo.setFechaCambioEstado(LocalDateTime.of(2026, 12, 3, 10, 30));
        titulo.setMotivoCambioEstado(MOTIVO);
        tituloRepository.save(titulo);
    }

    @Test
    void paginaRevocado_muestraEstadoDatosMinimosYFecha_sinSesion() throws Exception {
        mockMvc.perform(get("/verificar/{codigo}", CODIGO_REVOCADO))
                .andExpect(status().isGone())
                .andExpect(content().string(containsString("Revocado")))
                .andExpect(content().string(containsString("Revoked")))
                .andExpect(content().string(containsString("Graduada Estado")))
                .andExpect(content().string(containsString("Licenciatura en Ingenieria de Software")))
                .andExpect(content().string(containsString("3 de diciembre de 2026")))
                .andExpect(content().string(containsString("December 3, 2026")))
                .andExpect(content().string(not(containsString(DOCUMENTO))))
                .andExpect(content().string(not(containsString("No coincide"))))
                .andExpect(content().string(not(containsString("Título válido"))))
                .andExpect(content().string(not(containsString("Pida al graduado"))));
    }

    @Test
    void paginaSustituido_muestraAvisoDeCredencialVigente() throws Exception {
        mockMvc.perform(get("/verificar/{codigo}", CODIGO_SUSTITUIDO))
                .andExpect(status().isGone())
                .andExpect(content().string(containsString("Sustituido")))
                .andExpect(content().string(containsString("Replaced")))
                .andExpect(content().string(containsString("Pida al graduado la credencial vigente")))
                .andExpect(content().string(containsString("Ask the graduate for the current credential")))
                .andExpect(content().string(containsString("3 de diciembre de 2026")));
    }

    @Test
    void elMotivoNuncaApareceEnLaVerificacionPublica() throws Exception {
        for (String codigo : new String[] {CODIGO_REVOCADO, CODIGO_SUSTITUIDO}) {
            mockMvc.perform(get("/verificar/{codigo}", codigo))
                    .andExpect(content().string(not(containsString(MOTIVO))))
                    .andExpect(content().string(not(containsString("aprobador.interno"))));
            mockMvc.perform(get("/api/verificar/{codigo}", codigo))
                    .andExpect(content().string(not(containsString(MOTIVO))))
                    .andExpect(content().string(not(containsString("aprobador.interno"))));
        }
    }

    @Test
    void apiRevocado_noEsValidoYDiceElEstado() throws Exception {
        mockMvc.perform(get("/api/verificar/{codigo}", CODIGO_REVOCADO))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.estado").value("REVOCADO"))
                .andExpect(jsonPath("$.mensaje").value("Revocado · Revoked"))
                .andExpect(jsonPath("$.fechaCambio").value("2026-12-03"))
                .andExpect(jsonPath("$.documentoEnmascarado").value("•-•••-••21"))
                .andExpect(jsonPath("$.huella").doesNotExist());
    }

    @Test
    void apiSustituido_incluyeElAvisoDeCredencialVigente() throws Exception {
        mockMvc.perform(get("/api/verificar/{codigo}", CODIGO_SUSTITUIDO))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.estado").value("SUSTITUIDO"))
                .andExpect(jsonPath("$.mensaje").value(containsString("Sustituido · Replaced")))
                .andExpect(jsonPath("$.mensaje").value(containsString(
                        "Pida al graduado la credencial vigente · Ask the graduate for the current credential")));
    }
}
