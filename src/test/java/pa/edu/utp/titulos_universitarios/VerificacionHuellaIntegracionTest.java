package pa.edu.utp.titulos_universitarios;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Consumer;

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
 * T-2.8.3 (HU-2.8): la verificacion publica muestra la huella (CA3) y avisa
 * "No coincide con la emision" si los datos cambiaron despues de emitir (CA4).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VerificacionHuellaIntegracionTest {

    private static final String CODIGO = "55555555-5555-4555-8555-555555555555";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TituloRepository tituloRepository;

    @Autowired
    private GraduadoRepository graduadoRepository;

    private Long tituloId;
    private String huella;

    @BeforeEach
    void prepararTitulo() {
        tituloRepository.deleteAll();
        graduadoRepository.deleteAll();

        Graduado graduado = graduadoRepository.save(
                new Graduado(TipoDocumento.CEDULA, "8-555-555", "Ana Perez"));
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Perez");
        titulo.setNombreTitulo("Licenciatura en Ingenieria de Software");
        titulo.setFechaRegistro(LocalDate.of(2026, 10, 1));
        titulo.setEstado(EstadoTitulo.APROBADO);
        titulo.setIdentificador(CODIGO);
        titulo.setGraduado(graduado);
        titulo.setFechaRevision(LocalDateTime.of(2026, 10, 10, 9, 0));
        titulo.setRevisadoPor("aprobador1");
        huella = HuellaIntegridad.calcular(titulo);
        titulo.setHuellaIntegridad(huella);
        tituloId = tituloRepository.save(titulo).getId();
    }

    private String pagina() throws Exception {
        return mockMvc.perform(get("/verificar/" + CODIGO))
                .andReturn().getResponse().getContentAsString();
    }

    private void cambiar(Consumer<Titulo> cambio) {
        Titulo titulo = tituloRepository.findById(tituloId).orElseThrow();
        cambio.accept(titulo);
        tituloRepository.save(titulo);
    }

    @Test
    void ca3_tituloSinCambios_muestraLaHuellaEnOchoGruposDeOcho() throws Exception {
        mockMvc.perform(get("/verificar/" + CODIGO)).andExpect(status().isOk());
        String html = pagina();

        assertTrue(html.contains(HuellaIntegridad.formatear(huella)));
        assertTrue(html.contains("Huella de integridad"));
        assertTrue(html.contains("Integrity fingerprint"));
        assertTrue(html.contains("Título válido"));
        assertFalse(html.contains("No coincide con la emisión"));
    }

    @Test
    void ca3_laHuellaDeLaVerificacionEsLaMismaQueImprimeLaCredencial() throws Exception {
        Titulo titulo = tituloRepository.findById(tituloId).orElseThrow();
        String enCredencial = HuellaIntegridad.formatear(titulo.getHuellaIntegridad());

        assertTrue(pagina().contains(enCredencial));
    }

    @Test
    void ca4_cambiarElNombreDelGraduado_noCoincide() throws Exception {
        cambiar(t -> t.setNombreGraduado("Ana Perez Modificada"));
        assertNoCoincide();
    }

    @Test
    void ca4_cambiarElNombreDelTitulo_noCoincide() throws Exception {
        cambiar(t -> t.setNombreTitulo("Doctorado en Ingenieria de Software"));
        assertNoCoincide();
    }

    @Test
    void ca4_cambiarLaFechaDeEmision_noCoincide() throws Exception {
        cambiar(t -> t.setFechaRevision(LocalDateTime.of(2026, 10, 11, 9, 0)));
        assertNoCoincide();
    }

    @Test
    void ca4_cambiarElNumeroDeDocumento_noCoincide() throws Exception {
        Graduado graduado = graduadoRepository.findAll().get(0);
        graduado.setNumeroDocumento("8-555-556");
        graduadoRepository.save(graduado);
        assertNoCoincide();
    }

    @Test
    void ca4_cambiarElTipoDeDocumento_noCoincide() throws Exception {
        Graduado graduado = graduadoRepository.findAll().get(0);
        graduado.setTipoDocumento(TipoDocumento.PASAPORTE);
        graduadoRepository.save(graduado);
        assertNoCoincide();
    }

    @Test
    void ca4_noMuestraLosDatosDelTituloNiLaHuella() throws Exception {
        cambiar(t -> t.setNombreGraduado("Ana Perez Modificada"));
        String html = pagina();

        assertFalse(html.contains("Ana Perez"));
        assertFalse(html.contains("Licenciatura"));
        assertFalse(html.contains("8-555-555"));
        assertFalse(html.contains(HuellaIntegridad.formatear(huella)));
        assertFalse(html.contains("Título válido"));
        assertTrue(html.contains(CODIGO));
        assertTrue(html.contains("Consultado"));
        assertTrue(html.contains("Comuníquese con la institución"));
        assertTrue(html.contains("Does not match the issued record"));
    }

    @Test
    void ca7_unTituloAprobadoSinHuellaGuardadaSigueSiendoValido() throws Exception {
        cambiar(t -> t.setHuellaIntegridad(null));

        mockMvc.perform(get("/verificar/" + CODIGO)).andExpect(status().isOk());
        assertTrue(pagina().contains("Título válido"));
    }

    private void assertNoCoincide() throws Exception {
        mockMvc.perform(get("/verificar/" + CODIGO)).andExpect(status().isConflict());
        String html = pagina();
        assertTrue(html.contains("No coincide con la emisión"));
        assertFalse(html.contains("Título válido"));
    }
}
