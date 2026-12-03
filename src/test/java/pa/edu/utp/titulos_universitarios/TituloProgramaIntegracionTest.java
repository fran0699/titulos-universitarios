package pa.edu.utp.titulos_universitarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import pa.edu.utp.titulos_universitarios.config.CatalogoProgramasInitializer;
import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.Programa;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
import pa.edu.utp.titulos_universitarios.repository.GraduadoRepository;
import pa.edu.utp.titulos_universitarios.repository.ProgramaRepository;

/**
 * T-1.11.2 (HU-1.11, CA4 a CA6): al registrar un titulo el servidor solo acepta
 * el nombre de un programa activo del catalogo y guarda el nombre del catalogo.
 *
 * @Transactional deshace al terminar todo lo que cada prueba guarde.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TituloProgramaIntegracionTest {

    private static final String PROGRAMA = "Licenciatura en Ingeniería de Software";

    @Autowired
    private TituloService tituloService;

    @Autowired
    private TituloRepository tituloRepository;

    @Autowired
    private GraduadoRepository graduadoRepository;

    @Autowired
    private ProgramaRepository programaRepository;

    @Autowired
    private CatalogoProgramasInitializer inicializador;

    private Titulo solicitud(String nombrePrograma, String documento) {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo(nombrePrograma);

        Graduado graduado = new Graduado();
        graduado.setTipoDocumento(TipoDocumento.CEDULA);
        graduado.setNumeroDocumento(documento);
        titulo.setGraduado(graduado);

        return titulo;
    }

    // CA4: el nombre exacto de un programa activo se acepta y se guarda tal cual.
    @Test
    void nombreExactoDelCatalogo_seAceptaYSeGuarda() {
        Titulo guardado = tituloService.registrar(solicitud(PROGRAMA, "8-111-111"), "registrador1");

        assertEquals(PROGRAMA, guardado.getNombreTitulo());
        assertEquals(EstadoTitulo.PENDIENTE, guardado.getEstado());
    }

    // CA4: sin distinguir mayusculas y sin espacios al inicio o al final; se guarda
    // el nombre como esta en el catalogo.
    @Test
    void mayusculasYEspacios_seAceptanYSeGuardaElNombreDelCatalogo() {
        Titulo guardado = tituloService.registrar(
                solicitud("   LICENCIATURA EN INGENIERÍA DE SOFTWARE  ", "8-222-222"),
                "registrador1");

        assertEquals(PROGRAMA, guardado.getNombreTitulo());
    }

    // CA4: un nombre que no esta en el catalogo se rechaza junto al campo.
    @Test
    void programaQueNoEstaEnElCatalogo_seRechazaYNoSeGuarda() {
        long antes = tituloRepository.count();

        TituloValidationException error = assertThrows(
                TituloValidationException.class,
                () -> tituloService.registrar(
                        solicitud("Licenciatura en Magia y Hechicería", "8-333-333"),
                        "registrador1"));

        assertEquals("nombreTitulo", error.getCampo());
        assertTrue(error.getMessage().contains("Elija un programa del catálogo"));
        assertEquals(antes, tituloRepository.count());
    }

    // El caso que motivo la historia: una forma abreviada ya no se acepta.
    @Test
    void formaAbreviadaDelNombre_seRechaza() {
        TituloValidationException error = assertThrows(
                TituloValidationException.class,
                () -> tituloService.registrar(
                        solicitud("Lic. en Ing. de Software", "8-444-444"), "registrador1"));

        assertEquals("nombreTitulo", error.getCampo());
    }

    // Las tildes cuentan, igual que en la busqueda de HU-1.8.
    @Test
    void sinLasTildes_seRechaza() {
        TituloValidationException error = assertThrows(
                TituloValidationException.class,
                () -> tituloService.registrar(
                        solicitud("Licenciatura en Ingenieria de Software", "8-555-555"),
                        "registrador1"));

        assertEquals("nombreTitulo", error.getCampo());
    }

    // CA5: un programa inactivo no se acepta.
    @Test
    void programaInactivo_seRechaza() {
        Programa programa = programaRepository.findFirstByNombreIgnoreCase(PROGRAMA).orElseThrow();
        programa.setActivo(false);
        programaRepository.saveAndFlush(programa);

        TituloValidationException error = assertThrows(
                TituloValidationException.class,
                () -> tituloService.registrar(solicitud(PROGRAMA, "8-666-666"), "registrador1"));

        assertEquals("nombreTitulo", error.getCampo());
    }

    // CA5: los titulos ya registrados conservan su nombre, aunque su programa se
    // desactive o no este en el catalogo.
    @Test
    void tituloYaRegistrado_conservaSuNombre() throws Exception {
        Graduado graduado = graduadoRepository.save(
                new Graduado(TipoDocumento.CEDULA, "8-777-777", "Ana Pérez"));
        Titulo anterior = new Titulo("Ana Pérez", "Lic. en Ing. de Software", LocalDate.now());
        anterior.setGraduado(graduado);
        anterior.setEstado(EstadoTitulo.PENDIENTE);
        Long id = tituloRepository.saveAndFlush(anterior).getId();

        Programa programa = programaRepository.findFirstByNombreIgnoreCase(PROGRAMA).orElseThrow();
        programa.setActivo(false);
        programaRepository.saveAndFlush(programa);
        inicializador.cargar();

        assertEquals("Lic. en Ing. de Software",
                tituloRepository.findById(id).orElseThrow().getNombreTitulo());
    }

    // CA6: la regla de duplicados no cambia; como se guarda el nombre del catalogo,
    // escribirlo de otra forma de mayusculas tambien se detecta.
    @Test
    void duplicadoDelMismoGraduado_seSigueDetectando() {
        tituloService.registrar(solicitud(PROGRAMA, "8-888-888"), "registrador1");

        TituloValidationException error = assertThrows(
                TituloValidationException.class,
                () -> tituloService.registrar(
                        solicitud("licenciatura en ingeniería de software", "8-888-888"),
                        "registrador1"));

        assertEquals("nombreTitulo", error.getCampo());
        assertTrue(error.getMessage().contains("ya tiene registrado ese título"));
    }
}
