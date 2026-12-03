package pa.edu.utp.titulos_universitarios.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import pa.edu.utp.titulos_universitarios.entity.Programa;
import pa.edu.utp.titulos_universitarios.repository.ProgramaRepository;

/**
 * T-1.11.2 (HU-1.11, CA1 y CA2): el catalogo del archivo se carga completo al
 * iniciar, sin duplicados, y una segunda carga no agrega nada.
 *
 * @Transactional deshace al terminar lo que cada prueba cambie en la tabla.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CatalogoProgramasInitializerTest {

    @Autowired
    private ProgramaRepository programas;

    @Autowired
    private CatalogoProgramasInitializer inicializador;

    // Metrica «Carga del catalogo»: programas en la tabla ÷ filas del archivo = 100 %.
    @Test
    void alIniciar_laTablaTieneTodasLasFilasDelArchivo() throws IOException {
        List<String> filas = filasDelArchivo();

        assertTrue(filas.size() >= 160,
                "el catalogo oficial trae unos 160 programas, el archivo tiene " + filas.size());
        assertEquals(filas.size(), programas.count());
    }

    // CA2: no duplica; una segunda carga no agrega nada.
    @Test
    void cargarOtraVez_noAgregaNiDuplica() throws IOException {
        long antes = programas.count();

        int agregados = inicializador.cargar();

        assertEquals(0, agregados);
        assertEquals(antes, programas.count());
    }

    // CA2: carga los programas que falten.
    @Test
    void siFaltaUnPrograma_laCargaLoRepone() throws IOException {
        Programa software = programas
                .findFirstByNombreIgnoreCase("Licenciatura en Ingeniería de Software")
                .orElseThrow();
        programas.delete(software);
        programas.flush();

        int agregados = inicializador.cargar();

        assertEquals(1, agregados);
        assertTrue(programas.existsByNombreIgnoreCase("Licenciatura en Ingeniería de Software"));
    }

    // CA2: un programa que ya esta no se toca, asi uno desactivado a mano sigue inactivo.
    @Test
    void unProgramaDesactivado_seguiraInactivoDespuesDeCargar() throws IOException {
        Programa software = programas
                .findFirstByNombreIgnoreCase("Licenciatura en Ingeniería de Software")
                .orElseThrow();
        software.setActivo(false);
        programas.saveAndFlush(software);

        inicializador.cargar();

        assertFalse(programas
                .findFirstByNombreIgnoreCase("Licenciatura en Ingeniería de Software")
                .orElseThrow()
                .isActivo());
    }

    // CA1: los nombres con coma (van entre comillas en el archivo) se leen enteros.
    @Test
    void losNombresConComa_seCarganEnteros() {
        Programa programa = programas
                .findFirstByNombreIgnoreCase("Postgrado en Diseño, Gestión y Dirección de Proyectos")
                .orElseThrow();

        assertEquals("Varias facultades", programa.getFacultad());
    }

    // CA1: reglas para armar el archivo.
    @Test
    void elCatalogo_siguelasReglasDeLaHistoria() {
        Set<String> nombres = new HashSet<>();

        for (Programa programa : programas.findAll()) {
            String nombre = programa.getNombre();

            assertTrue(nombre.length() >= 5 && nombre.length() <= 150, nombre);
            assertFalse(nombre.matches(".*\\(\\d\\)?.*"), "sin marcas de nota: " + nombre);
            assertFalse(nombre.contains(" y Postgrado en "), "dos programas, no uno: " + nombre);
            assertFalse(programa.getFacultad().isBlank(), nombre);
            assertTrue(programa.isActivo(), nombre);
            assertTrue(nombres.add(nombre.toLowerCase()), "repetido: " + nombre);
        }

        // «Maestría y Postgrado en X» son dos programas.
        assertTrue(programas.existsByNombreIgnoreCase("Maestría en Ingeniería de Software"));
        assertTrue(programas.existsByNombreIgnoreCase("Postgrado en Ingeniería de Software"));
        // Sin la marca de nota «(2)» del documento.
        assertTrue(programas.existsByNombreIgnoreCase(
                "Licenciatura en Desarrollo y Gestión de Software"));
    }

    private List<String> filasDelArchivo() throws IOException {
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(
                new ClassPathResource("catalogo/programas.csv").getInputStream(),
                StandardCharsets.UTF_8))) {

            List<String> filas = lector.lines()
                    .map(String::strip)
                    .filter(linea -> !linea.isEmpty() && !linea.startsWith("#"))
                    .toList();

            // La primera linea sin comentario es el encabezado.
            return filas.subList(1, filas.size());
        }
    }
}
