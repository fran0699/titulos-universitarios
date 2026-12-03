package pa.edu.utp.titulos_universitarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pa.edu.utp.titulos_universitarios.entity.AccionAuditoria;
import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.Programa;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
import pa.edu.utp.titulos_universitarios.repository.GraduadoRepository;

@ExtendWith(MockitoExtension.class)
class TituloServiceTest {

    @Mock
    private TituloRepository tituloRepository;

    @Mock
    private GraduadoRepository graduadoRepository;

    @Mock
    private IdentificadorGenerator identificadorGenerator;

    @Mock
    private AuditoriaService auditoriaService;

    @Mock
    private CredencialPdfService credencialPdfService;

    @Mock
    private ProgramaService programaService;

    @InjectMocks
    private TituloService tituloService;

    // HU-1.11: en estas pruebas todo nombre de programa existe en el catalogo;
    // la validacion del catalogo se prueba en TituloProgramaIntegracionTest.
    @BeforeEach
    void catalogoAceptaTodo() {
        lenient().when(programaService.buscarActivoPorNombre(any()))
                .thenAnswer(invocacion -> Optional.of(new Programa(
                        invocacion.getArgument(0), "Facultad de prueba", true)));
    }

    private Graduado graduadoValido() {
        return new Graduado(
                TipoDocumento.CEDULA,
                "8-123-456",
                "Ana Pérez"
        );
    }

    private Titulo tituloPendiente() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");
        titulo.setEstado(EstadoTitulo.PENDIENTE);
        return titulo;
    }

    private void prepararRegistro(Titulo titulo) {
        titulo.setGraduado(graduadoValido());

        when(graduadoRepository
                .findByTipoDocumentoAndNumeroDocumento(
                        TipoDocumento.CEDULA, "8-123-456"))
                .thenReturn(Optional.empty());

        when(graduadoRepository.save(any(Graduado.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(tituloRepository.save(titulo)).thenReturn(titulo);
    }

    @Test
    void tituloValido_debeGuardarseConFechaDeRegistro() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");

        prepararRegistro(titulo);

        Titulo resultado = tituloService.registrar(titulo, "registrador1");

        assertEquals(titulo, resultado);
        assertNotNull(resultado.getFechaRegistro());
        verify(graduadoRepository).save(any(Graduado.class));
        verify(tituloRepository).save(titulo);
    }

    @Test
    void tituloInvalido_noDebeGuardarse() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado(" ");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");

        assertThrows(
                IllegalArgumentException.class,
                () -> tituloService.registrar(titulo, "registrador1")
        );

        verifyNoInteractions(tituloRepository, graduadoRepository);
    }

    @Test
    void tituloRegistrado_debeQuedarPendienteAunqueVengaConOtroEstado() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");
        titulo.setEstado(EstadoTitulo.APROBADO);
        titulo.setRevisadoPor("intruso");
        titulo.setIdentificador("falso");

        prepararRegistro(titulo);

        Titulo resultado = tituloService.registrar(titulo, "registrador1");

        assertEquals(EstadoTitulo.PENDIENTE, resultado.getEstado());
        assertNull(resultado.getRevisadoPor());
        assertNull(resultado.getFechaRevision());
        assertNull(resultado.getIdentificador());
    }

    @Test
    void aprobarTituloPendiente_debeQuedarAprobadoConRevisorFechaEIdentificador() {
        Titulo titulo = tituloPendiente();

        when(tituloRepository.findById(1L)).thenReturn(Optional.of(titulo));
        when(identificadorGenerator.generar()).thenReturn("ID-123");
        when(tituloRepository.save(titulo)).thenReturn(titulo);

        Titulo resultado = tituloService.aprobar(1L, "aprobador1");

        assertEquals(EstadoTitulo.APROBADO, resultado.getEstado());
        assertEquals("aprobador1", resultado.getRevisadoPor());
        assertNotNull(resultado.getFechaRevision());
        assertEquals("ID-123", resultado.getIdentificador());

        verify(identificadorGenerator).generar();
        verify(tituloRepository).save(titulo);
    }

    @Test
    void aprobarTituloPendiente_debeGuardarSuHuellaDeIntegridad() {
        Titulo titulo = tituloPendiente();
        titulo.setGraduado(graduadoValido());

        when(tituloRepository.findById(1L)).thenReturn(Optional.of(titulo));
        when(identificadorGenerator.generar()).thenReturn("ID-123");
        when(tituloRepository.save(titulo)).thenReturn(titulo);

        Titulo resultado = tituloService.aprobar(1L, "aprobador1");

        assertNotNull(resultado.getHuellaIntegridad());
        assertEquals(HuellaIntegridad.calcular(resultado), resultado.getHuellaIntegridad());
    }

    @Test
    void rechazarTituloPendiente_debeQuedarRechazadoConRevisorYFecha() {
        Titulo titulo = tituloPendiente();

        when(tituloRepository.findById(1L)).thenReturn(Optional.of(titulo));
        when(tituloRepository.save(titulo)).thenReturn(titulo);

        Titulo resultado = tituloService.rechazar(1L, "aprobador1");

        assertEquals(EstadoTitulo.RECHAZADO, resultado.getEstado());
        assertEquals("aprobador1", resultado.getRevisadoPor());
        assertNotNull(resultado.getFechaRevision());
        assertNull(resultado.getIdentificador());

        verify(tituloRepository).save(titulo);
    }

    @Test
    void aprobarTituloYaAprobado_debeFallarSinGuardar() {
        Titulo titulo = tituloPendiente();
        titulo.setEstado(EstadoTitulo.APROBADO);

        when(tituloRepository.findById(1L)).thenReturn(Optional.of(titulo));

        assertThrows(
                IllegalStateException.class,
                () -> tituloService.aprobar(1L, "aprobador1")
        );

        verify(tituloRepository, never()).save(any());
    }

    @Test
    void aprobarTituloInexistente_debeFallarSinGuardar() {
        when(tituloRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> tituloService.aprobar(99L, "aprobador1")
        );

        verify(tituloRepository, never()).save(any());
    }

    @Test
    void aprobarSinUsuario_debeFallarSinConsultarLaBase() {
        assertThrows(
                IllegalArgumentException.class,
                () -> tituloService.aprobar(1L, " ")
        );

        verifyNoInteractions(tituloRepository);
    }

    @Test
    void listarPendientes_devuelveSoloLosPendientesDelRepositorio() {
        Titulo pendiente = tituloPendiente();

        when(tituloRepository.findByEstado(EstadoTitulo.PENDIENTE))
                .thenReturn(List.of(pendiente));

        List<Titulo> resultado = tituloService.listarPendientes();

        assertEquals(1, resultado.size());
        assertEquals(EstadoTitulo.PENDIENTE, resultado.get(0).getEstado());
        verify(tituloRepository).findByEstado(EstadoTitulo.PENDIENTE);
    }

    @Test
    void registrar_debeReutilizarGraduadoExistente() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");
        titulo.setGraduado(graduadoValido());

        Graduado graduadoExistente = new Graduado(
                TipoDocumento.CEDULA,
                "8-123-456",
                "Ana Pérez"
        );

        when(graduadoRepository
                .findByTipoDocumentoAndNumeroDocumento(
                        TipoDocumento.CEDULA, "8-123-456"))
                .thenReturn(Optional.of(graduadoExistente));

        when(tituloRepository
                .findByGraduado_IdAndNombreTituloIgnoreCaseAndEstadoIn(
                        graduadoExistente.getId(),
                        "Licenciatura en Desarrollo de Software",
                        List.of(EstadoTitulo.PENDIENTE, EstadoTitulo.APROBADO)))
                .thenReturn(List.of());

        when(tituloRepository.save(titulo)).thenReturn(titulo);

        Titulo resultado = tituloService.registrar(titulo, "registrador1");

        assertEquals(graduadoExistente, resultado.getGraduado());

        verify(graduadoRepository, never()).save(any(Graduado.class));
        verify(tituloRepository).save(titulo);
    }

    @Test
    void registrar_mismoDocumentoConOtroNombre_debeFallar() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Carlos Pérez");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");
        titulo.setGraduado(graduadoValido());

        Graduado graduadoExistente = new Graduado(
                TipoDocumento.CEDULA,
                "8-123-456",
                "Ana Pérez"
        );

        when(graduadoRepository
                .findByTipoDocumentoAndNumeroDocumento(
                        TipoDocumento.CEDULA, "8-123-456"))
                .thenReturn(Optional.of(graduadoExistente));

        assertThrows(
                IllegalArgumentException.class,
                () -> tituloService.registrar(titulo, "registrador1")
        );

        verify(graduadoRepository, never()).save(any(Graduado.class));
        verify(tituloRepository, never()).save(any(Titulo.class));
    }

    @Test
    void registrar_tituloDuplicado_debeFallar() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");
        titulo.setGraduado(graduadoValido());

        Graduado graduadoExistente = new Graduado(
                TipoDocumento.CEDULA,
                "8-123-456",
                "Ana Pérez"
        );

        when(graduadoRepository
                .findByTipoDocumentoAndNumeroDocumento(
                        TipoDocumento.CEDULA, "8-123-456"))
                .thenReturn(Optional.of(graduadoExistente));

        when(tituloRepository
                .findByGraduado_IdAndNombreTituloIgnoreCaseAndEstadoIn(
                        graduadoExistente.getId(),
                        "Licenciatura en Desarrollo de Software",
                        List.of(EstadoTitulo.PENDIENTE, EstadoTitulo.APROBADO)))
                .thenReturn(List.of(new Titulo()));

        assertThrows(
                IllegalArgumentException.class,
                () -> tituloService.registrar(titulo, "registrador1")
        );

        verify(graduadoRepository, never()).save(any(Graduado.class));
        verify(tituloRepository, never()).save(any(Titulo.class));
    }

    @Test
    void contarPendientes_devuelveLaCantidadDelRepositorio() {
        when(tituloRepository.countByEstado(EstadoTitulo.PENDIENTE))
                .thenReturn(3L);

        long resultado = tituloService.contarPendientes();

        assertEquals(3L, resultado);
        verify(tituloRepository).countByEstado(EstadoTitulo.PENDIENTE);
    }

    @Test
    void registrar_debeReemplazarFechaEnviadaPorFechaActual() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");
        titulo.setFechaRegistro(LocalDate.of(2020, 1, 1));

        prepararRegistro(titulo);

        Titulo resultado = tituloService.registrar(titulo, "registrador1");

        assertEquals(LocalDate.now(), resultado.getFechaRegistro());
        verify(tituloRepository).save(titulo);
    }

    // T-3.3.2 (HU-3.3): cada accion deja su evento de auditoria con el usuario
    // de la sesion; una accion que falla no deja ninguno.

    @Test
    void registrarExitoso_debeAuditarConAccionRegistrarYUsuarioDeLaSesion() {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo("Licenciatura en Desarrollo de Software");

        prepararRegistro(titulo);

        tituloService.registrar(titulo, "registrador1");

        verify(auditoriaService).registrarEvento(
                eq(AccionAuditoria.REGISTRAR), eq("registrador1"), any(), any());
    }

    @Test
    void aprobar_debeAuditarConAccionAprobarYUsuarioDeLaSesion() {
        Titulo titulo = tituloPendiente();

        when(tituloRepository.findById(1L)).thenReturn(Optional.of(titulo));
        when(identificadorGenerator.generar()).thenReturn("ID-123");
        when(tituloRepository.save(titulo)).thenReturn(titulo);

        tituloService.aprobar(1L, "aprobador1");

        verify(auditoriaService).registrarEvento(
                eq(AccionAuditoria.APROBAR), eq("aprobador1"), any(), any());
    }

    @Test
    void rechazar_debeAuditarConAccionRechazarYUsuarioDeLaSesion() {
        Titulo titulo = tituloPendiente();

        when(tituloRepository.findById(1L)).thenReturn(Optional.of(titulo));
        when(tituloRepository.save(titulo)).thenReturn(titulo);

        tituloService.rechazar(1L, "aprobador1");

        verify(auditoriaService).registrarEvento(
                eq(AccionAuditoria.RECHAZAR), eq("aprobador1"), any(), any());
    }

    @Test
    void accionQueFalla_noDebeDejarEvento() {
        Titulo titulo = tituloPendiente();
        titulo.setEstado(EstadoTitulo.APROBADO);

        when(tituloRepository.findById(1L)).thenReturn(Optional.of(titulo));

        assertThrows(
                IllegalStateException.class,
                () -> tituloService.aprobar(1L, "aprobador1")
        );

        verifyNoInteractions(auditoriaService);
    }
}
