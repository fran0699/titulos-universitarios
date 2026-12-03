package pa.edu.utp.titulos_universitarios;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import pa.edu.utp.titulos_universitarios.entity.Programa;
import pa.edu.utp.titulos_universitarios.repository.ProgramaRepository;

/**
 * T-1.11.3 (HU-1.11, CA3 a CA5): el campo «Programa» de «Registrar título» (P3)
 * sugiere los programas activos del catalogo y el servidor rechaza cualquier otro.
 *
 * @Transactional deshace al terminar lo que cada prueba guarde o desactive.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TituloProgramaFormularioIntegracionTest {

    private static final String PROGRAMA = "Licenciatura en Ingeniería de Software";
    private static final String ERROR = "Elija un programa del catálogo";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TituloRepository tituloRepository;

    @Autowired
    private ProgramaRepository programaRepository;

    private MockHttpServletRequestBuilder registrar(String programa, String documento) {
        return post("/titulos/nuevo")
                .with(user("registrador1").roles("REGISTRADOR"))
                .with(csrf())
                .param("tipoDocumento", "CEDULA")
                .param("numeroDocumento", documento)
                .param("nombreGraduado", "Ana Pérez")
                .param("nombreTitulo", programa);
    }

    // CA3: el campo se llama «Programa» y trae la lista de sugerencias (datalist).
    @Test
    void elFormulario_ofreceLosProgramasActivosComoSugerencias() throws Exception {
        mockMvc.perform(get("/titulos/nuevo").with(user("registrador1").roles("REGISTRADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Programa *")))
                .andExpect(content().string(containsString("list=\"programasCatalogo\"")))
                .andExpect(content().string(containsString("<datalist id=\"programasCatalogo\"")))
                .andExpect(content().string(containsString("value=\"" + PROGRAMA + "\"")))
                .andExpect(content().string(containsString(
                        "value=\"Maestría en Ingeniería de Software\"")))
                .andExpect(content().string(containsString(
                        "label=\"Facultad de Ingeniería de Sistemas Computacionales\"")));
    }

    // CA5: un programa inactivo no se sugiere.
    @Test
    void unProgramaInactivo_noSeSugiere() throws Exception {
        Programa programa = programaRepository.findFirstByNombreIgnoreCase(PROGRAMA).orElseThrow();
        programa.setActivo(false);
        programaRepository.saveAndFlush(programa);

        mockMvc.perform(get("/titulos/nuevo").with(user("registrador1").roles("REGISTRADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("value=\"" + PROGRAMA + "\""))))
                .andExpect(content().string(containsString(
                        "value=\"Maestría en Ingeniería de Software\"")));
    }

    // CA4: un nombre del catalogo (en otras mayusculas y con espacios) se acepta y
    // el titulo guarda el nombre tal como esta en el catalogo.
    @Test
    void programaDelCatalogo_seRegistraConElNombreDelCatalogo() throws Exception {
        long antes = tituloRepository.count();

        mockMvc.perform(registrar("  LICENCIATURA EN INGENIERÍA DE SOFTWARE ", "8-123-456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/titulos"));

        assertEquals(antes + 1, tituloRepository.count());
        assertTrue(tituloRepository.findAll().stream()
                .anyMatch(titulo -> PROGRAMA.equals(titulo.getNombreTitulo())));
    }

    // CA4: un nombre que no esta en el catalogo muestra el error junto al campo,
    // vuelve a mostrar las sugerencias y no guarda nada.
    @Test
    void programaFueraDelCatalogo_muestraElErrorJuntoAlCampo() throws Exception {
        long antes = tituloRepository.count();

        mockMvc.perform(registrar("Lic. en Ing. de Software", "8-234-567"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(ERROR)))
                .andExpect(content().string(containsString("<datalist id=\"programasCatalogo\"")))
                .andExpect(content().string(containsString("value=\"" + PROGRAMA + "\"")));

        assertEquals(antes, tituloRepository.count());
    }

    // CA4: dejar el programa vacio tambien pide elegir uno del catalogo.
    @Test
    void programaVacio_pideElegirUnoDelCatalogo() throws Exception {
        long antes = tituloRepository.count();

        mockMvc.perform(registrar("", "8-345-678"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(ERROR)));

        assertEquals(antes, tituloRepository.count());
    }

    // CA5: un programa inactivo se rechaza aunque se escriba entero.
    @Test
    void programaInactivo_seRechazaEnElFormulario() throws Exception {
        Programa programa = programaRepository.findFirstByNombreIgnoreCase(PROGRAMA).orElseThrow();
        programa.setActivo(false);
        programaRepository.saveAndFlush(programa);
        long antes = tituloRepository.count();

        mockMvc.perform(registrar(PROGRAMA, "8-456-789"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(ERROR)));

        assertEquals(antes, tituloRepository.count());
    }

    // Metrica «Consistencia»: titulos nuevos con un nombre que no esta en el catalogo = 0.
    @Test
    void ningunNombreFueraDelCatalogo_creaUnTitulo() throws Exception {
        long antes = tituloRepository.count();

        for (String intento : new String[] {
                "Licenciatura en Ingenieria de Software",
                "Ingeniería de Software",
                "Licenciatura en Ingeniería de Software y algo más",
                "<script>alert(1)</script>"}) {
            mockMvc.perform(registrar(intento, "8-567-890"))
                    .andExpect(status().isOk());
        }

        assertEquals(antes, tituloRepository.count());
    }
}
