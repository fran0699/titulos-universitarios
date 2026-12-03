package pa.edu.utp.titulos_universitarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

import io.micrometer.core.instrument.MeterRegistry;
import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
import pa.edu.utp.titulos_universitarios.repository.GraduadoRepository;

/**
 * Acuerdos HU-2.8 / HU-3.5 y HU-2.8 / HU-4.12: la API incluye la huella en el
 * 200, responde 409 cuando los datos cambiaron despues de emitir, y esa consulta
 * se cuenta como "no_coincide" sin sumar hojas de papel evitado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VerificacionApiHuellaIntegracionTest {

    private static final String CODIGO = "66666666-6666-4666-8666-666666666666";
    private static final String NO_COINCIDE =
            "{\"valido\":false,\"mensaje\":\"No coincide con la emisión · Does not match the issued record\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TituloRepository tituloRepository;

    @Autowired
    private GraduadoRepository graduadoRepository;

    @Autowired
    private MeterRegistry registro;

    private Long tituloId;
    private String huella;

    @BeforeEach
    void prepararTitulo() {
        tituloRepository.deleteAll();
        graduadoRepository.deleteAll();

        Graduado graduado = graduadoRepository.save(
                new Graduado(TipoDocumento.CEDULA, "8-666-666", "Luis Mora"));
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Luis Mora");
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

    private double contador(String nombre, String resultado) {
        var busqueda = registro.find(nombre);
        if (resultado != null) {
            busqueda = busqueda.tag("resultado", resultado);
        }
        var counter = busqueda.counter();
        return counter == null ? 0 : counter.count();
    }

    private void alterarNombre() {
        Titulo titulo = tituloRepository.findById(tituloId).orElseThrow();
        titulo.setNombreGraduado("Luis Mora Modificado");
        tituloRepository.save(titulo);
    }

    @Test
    void tituloSinCambios_da200ConLaHuellaDe64CaracteresSinEspacios() throws Exception {
        mockMvc.perform(get("/api/verificar/{c}", CODIGO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.huella").value(huella))
                .andExpect(jsonPath("$.huella").value(
                        org.hamcrest.Matchers.matchesPattern("[0-9a-f]{64}")));
    }

    @Test
    void datosCambiadosDespuesDeEmitir_da409SinDatosDelTitulo() throws Exception {
        alterarNombre();

        mockMvc.perform(get("/api/verificar/{c}", CODIGO))
                .andExpect(status().isConflict())
                .andExpect(content().json(NO_COINCIDE, true))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(header().string("X-Robots-Tag", "noindex"));
    }

    @Test
    void noCoincide_cuentaComoNoCoincideSinSumarHojas() throws Exception {
        alterarNombre();
        double noCoincideAntes = contador("titulos.verificaciones", "no_coincide");
        double validasAntes = contador("titulos.verificaciones", "valida");
        double hojasAntes = contador("titulos.papel.evitado.hojas", null);

        mockMvc.perform(get("/api/verificar/{c}", CODIGO)).andExpect(status().isConflict());

        assertEquals(noCoincideAntes + 1, contador("titulos.verificaciones", "no_coincide"));
        assertEquals(validasAntes, contador("titulos.verificaciones", "valida"));
        assertEquals(hojasAntes, contador("titulos.papel.evitado.hojas", null));
    }

    @Test
    void paginaPublica_tambienCuentaNoCoincide() throws Exception {
        alterarNombre();
        double antes = contador("titulos.verificaciones", "no_coincide");

        mockMvc.perform(get("/verificar/{c}", CODIGO));

        assertEquals(antes + 1, contador("titulos.verificaciones", "no_coincide"));
    }
}
