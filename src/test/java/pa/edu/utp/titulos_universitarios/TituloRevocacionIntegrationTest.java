package pa.edu.utp.titulos_universitarios;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
import pa.edu.utp.titulos_universitarios.repository.GraduadoRepository;

/** T-3.2.2 (HU-3.2): botones, confirmacion con motivo y permisos (MockMvc). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TituloRevocacionIntegrationTest {

    private static final String MOTIVO = "Fraude comprobado en el expediente";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TituloRepository tituloRepository;
    @Autowired
    private GraduadoRepository graduadoRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void limpiar() {
        jdbcTemplate.update("DELETE FROM eventos_auditoria");
        tituloRepository.deleteAll();
        graduadoRepository.deleteAll();
    }

    private Titulo persistir(String documento, EstadoTitulo estado) {
        Graduado graduado = graduadoRepository.save(
                new Graduado(TipoDocumento.CEDULA, documento, "Ana Pérez"));
        Titulo titulo = new Titulo(
                "Ana Pérez", "Licenciatura en Desarrollo de Software", LocalDate.now());
        titulo.setEstado(estado);
        titulo.setGraduado(graduado);
        titulo.setRevisadoPor("aprobador1");
        titulo.setFechaRevision(LocalDateTime.now());
        titulo.setIdentificador("0f8fad5b-d9cb-469f-a165-70867728950e");
        return tituloRepository.save(titulo);
    }

    // --- CA1: botones en el detalle

    @Test
    void detalleDeAprobado_aprobadorVeRevocarYSustituir() throws Exception {
        Titulo titulo = persistir("8-111-111", EstadoTitulo.APROBADO);

        mockMvc.perform(get("/titulos/{id}", titulo.getId())
                        .with(user("aprobador1").roles("APROBADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/titulos/" + titulo.getId() + "/revocar")))
                .andExpect(content().string(containsString("/titulos/" + titulo.getId() + "/sustituir")));
    }

    @Test
    void detalleDeAprobado_registradorNoVeLosBotones() throws Exception {
        Titulo titulo = persistir("8-222-222", EstadoTitulo.APROBADO);

        mockMvc.perform(get("/titulos/{id}", titulo.getId())
                        .with(user("registrador1").roles("REGISTRADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/revocar"))))
                .andExpect(content().string(not(containsString("/sustituir"))));
    }

    @Test
    void detalleDeTituloNoAprobado_noMuestraLosBotones() throws Exception {
        for (EstadoTitulo estado : new EstadoTitulo[] {
                EstadoTitulo.PENDIENTE, EstadoTitulo.RECHAZADO,
                EstadoTitulo.REVOCADO, EstadoTitulo.SUSTITUIDO}) {
            limpiar();
            Titulo titulo = persistir("8-333-333", estado);

            mockMvc.perform(get("/titulos/{id}", titulo.getId())
                            .with(user("aprobador1").roles("APROBADOR")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("/revocar"))))
                    .andExpect(content().string(not(containsString("/sustituir"))));
        }
    }

    // --- Pagina de confirmacion

    @Test
    void confirmacion_muestraDatosYPideMotivo() throws Exception {
        Titulo titulo = persistir("8-444-444", EstadoTitulo.APROBADO);

        mockMvc.perform(get("/titulos/{id}/revocar", titulo.getId())
                        .with(user("aprobador1").roles("APROBADOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("titulos/confirmar-cambio-estado"))
                .andExpect(content().string(containsString("¿Revocar el título")))
                .andExpect(content().string(containsString("name=\"motivo\"")));

        mockMvc.perform(get("/titulos/{id}/sustituir", titulo.getId())
                        .with(user("aprobador1").roles("APROBADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("¿Sustituir el título")));
    }

    @Test
    void confirmacion_deUnNoAprobado_vuelveALista() throws Exception {
        Titulo titulo = persistir("8-555-555", EstadoTitulo.PENDIENTE);

        mockMvc.perform(get("/titulos/{id}/revocar", titulo.getId())
                        .with(user("aprobador1").roles("APROBADOR")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/titulos"));
    }

    // --- Permisos

    @Test
    void soloElAprobadorPuedeUsarLasRutas() throws Exception {
        Titulo titulo = persistir("8-666-666", EstadoTitulo.APROBADO);

        for (String accion : new String[] {"revocar", "sustituir"}) {
            mockMvc.perform(get("/titulos/{id}/" + accion, titulo.getId())
                            .with(user("registrador1").roles("REGISTRADOR")))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/titulos/{id}/" + accion, titulo.getId())
                            .param("motivo", MOTIVO)
                            .with(user("registrador1").roles("REGISTRADOR")).with(csrf()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/titulos/{id}/" + accion, titulo.getId())
                            .param("motivo", MOTIVO)
                            .with(user("prometheus").roles("MONITOREO")).with(csrf()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/titulos/{id}/" + accion, titulo.getId()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
            // Sin CSRF, el aprobador tampoco puede enviar el POST.
            mockMvc.perform(post("/titulos/{id}/" + accion, titulo.getId())
                            .param("motivo", MOTIVO)
                            .with(user("aprobador1").roles("APROBADOR")))
                    .andExpect(status().isForbidden());
        }

        assertEquals(EstadoTitulo.APROBADO,
                tituloRepository.findById(titulo.getId()).orElseThrow().getEstado());
    }

    // --- Confirmar

    @Test
    void revocar_conMotivoValido_cambiaElEstadoYAudita() throws Exception {
        Titulo titulo = persistir("8-777-777", EstadoTitulo.APROBADO);

        mockMvc.perform(post("/titulos/{id}/revocar", titulo.getId())
                        .param("motivo", "  " + MOTIVO + "  ")
                        .with(user("aprobador1").roles("APROBADOR")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/titulos/" + titulo.getId()))
                .andExpect(flash().attribute("mensaje", "Título revocado correctamente."));

        Titulo recargado = tituloRepository.findById(titulo.getId()).orElseThrow();
        assertEquals(EstadoTitulo.REVOCADO, recargado.getEstado());
        assertEquals("aprobador1", recargado.getCambioEstadoPor());
        assertEquals(MOTIVO, recargado.getMotivoCambioEstado());

        Integer eventos = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM eventos_auditoria WHERE accion = 'REVOCAR' AND titulo_id = ?",
                Integer.class, titulo.getId());
        assertEquals(1, eventos);

        // El detalle muestra estado, quien, cuando y por que (CA2).
        mockMvc.perform(get("/titulos/{id}", titulo.getId())
                        .with(user("aprobador1").roles("APROBADOR")))
                .andExpect(content().string(containsString("Revocado")))
                .andExpect(content().string(containsString("aprobador1")))
                .andExpect(content().string(containsString(MOTIVO)));
    }

    @Test
    void sustituir_conMotivoValido_cambiaElEstado() throws Exception {
        Titulo titulo = persistir("8-888-888", EstadoTitulo.APROBADO);

        mockMvc.perform(post("/titulos/{id}/sustituir", titulo.getId())
                        .param("motivo", MOTIVO)
                        .with(user("aprobador1").roles("APROBADOR")).with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertEquals(EstadoTitulo.SUSTITUIDO,
                tituloRepository.findById(titulo.getId()).orElseThrow().getEstado());
    }

    @Test
    void motivoInvalido_muestraErrorJuntoAlCampoYNoCambiaNada() throws Exception {
        Titulo titulo = persistir("8-999-999", EstadoTitulo.APROBADO);

        mockMvc.perform(post("/titulos/{id}/revocar", titulo.getId())
                        .param("motivo", "corto")
                        .with(user("aprobador1").roles("APROBADOR")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("titulos/confirmar-cambio-estado"))
                .andExpect(content().string(containsString("El motivo debe tener entre 10 y 500 caracteres.")));

        mockMvc.perform(post("/titulos/{id}/revocar", titulo.getId())
                        .with(user("aprobador1").roles("APROBADOR")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("titulos/confirmar-cambio-estado"));

        assertEquals(EstadoTitulo.APROBADO,
                tituloRepository.findById(titulo.getId()).orElseThrow().getEstado());
    }

    @Test
    void cambioIrreversible_elServidorRechazaUnSegundoIntento() throws Exception {
        Titulo titulo = persistir("8-101-101", EstadoTitulo.REVOCADO);

        mockMvc.perform(post("/titulos/{id}/sustituir", titulo.getId())
                        .param("motivo", MOTIVO)
                        .with(user("aprobador1").roles("APROBADOR")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));

        assertEquals(EstadoTitulo.REVOCADO,
                tituloRepository.findById(titulo.getId()).orElseThrow().getEstado());
    }

    @Test
    void usuarioYFechaLosPoneElServidor_noElFormulario() throws Exception {
        Titulo titulo = persistir("8-202-202", EstadoTitulo.APROBADO);

        mockMvc.perform(post("/titulos/{id}/revocar", titulo.getId())
                        .param("motivo", MOTIVO)
                        .param("cambioEstadoPor", "intruso")
                        .param("estado", "SUSTITUIDO")
                        .with(user("aprobador1").roles("APROBADOR")).with(csrf()))
                .andExpect(status().is3xxRedirection());

        Titulo recargado = tituloRepository.findById(titulo.getId()).orElseThrow();
        assertEquals("aprobador1", recargado.getCambioEstadoPor());
        assertEquals(EstadoTitulo.REVOCADO, recargado.getEstado());
    }

    // --- CA4/CA6/CA7

    @Test
    void auditoria_permiteFiltrarRevocacionYSustitucion() throws Exception {
        for (String accion : new String[] {"REVOCAR", "SUSTITUIR"}) {
            mockMvc.perform(get("/auditoria").param("accion", accion)
                            .with(user("aprobador1").roles("APROBADOR")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("Selecciona una acción válida."))));
        }
        mockMvc.perform(get("/auditoria").with(user("aprobador1").roles("APROBADOR")))
                .andExpect(content().string(containsString("Revocación")))
                .andExpect(content().string(containsString("Sustitución")));
    }

    @Test
    void credencial_deRevocadoOSustituido_respondeIgualQueUnNoAprobado() throws Exception {
        Titulo revocado = persistir("8-303-303", EstadoTitulo.REVOCADO);
        mockMvc.perform(get("/titulos/{id}/credencial", revocado.getId())
                        .with(user("aprobador1").roles("APROBADOR")))
                .andExpect(status().isNotFound());

        limpiar();
        Titulo sustituido = persistir("8-404-404", EstadoTitulo.SUSTITUIDO);
        mockMvc.perform(get("/titulos/{id}/credencial", sustituido.getId())
                        .with(user("aprobador1").roles("APROBADOR")))
                .andExpect(status().isNotFound());
    }
}
