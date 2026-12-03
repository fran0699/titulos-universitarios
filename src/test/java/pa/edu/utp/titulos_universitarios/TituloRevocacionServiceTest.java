package pa.edu.utp.titulos_universitarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pa.edu.utp.titulos_universitarios.entity.AccionAuditoria;

/** T-3.2.1 (HU-3.2): transiciones de estado, motivo y auditoria. */
@ExtendWith(MockitoExtension.class)
class TituloRevocacionServiceTest {

    private static final String MOTIVO = "Error grave en los datos del título";

    @Mock
    private TituloRepository tituloRepository;
    @Mock
    private AuditoriaService auditoriaService;
    @Mock
    private IdentificadorGenerator identificadorGenerator;
    @Mock
    private CredencialPdfService credencialPdfService;
    @Mock
    private pa.edu.utp.titulos_universitarios.repository.GraduadoRepository graduadoRepository;

    @InjectMocks
    private TituloService tituloService;

    private Titulo titulo(EstadoTitulo estado) {
        Titulo titulo = new Titulo();
        titulo.setNombreGraduado("Ana Pérez");
        titulo.setNombreTitulo("Licenciatura en Software");
        titulo.setEstado(estado);
        lenient().when(tituloRepository.findById(1L)).thenReturn(Optional.of(titulo));
        lenient().when(tituloRepository.save(titulo)).thenReturn(titulo);
        return titulo;
    }

    @Test
    void revocar_unAprobado_guardaEstadoUsuarioFechaYMotivo() {
        Titulo titulo = titulo(EstadoTitulo.APROBADO);

        Titulo resultado = tituloService.revocar(1L, "  " + MOTIVO + "  ", "aprobador1");

        assertEquals(EstadoTitulo.REVOCADO, resultado.getEstado());
        assertEquals("aprobador1", resultado.getCambioEstadoPor());
        assertNotNull(resultado.getFechaCambioEstado());
        assertEquals(MOTIVO, resultado.getMotivoCambioEstado());
        verify(auditoriaService).registrarEvento(
                eq(AccionAuditoria.REVOCAR), eq("aprobador1"), any(), contains(MOTIVO));
    }

    @Test
    void sustituir_unAprobado_guardaEstadoSustituidoYAudita() {
        titulo(EstadoTitulo.APROBADO);

        Titulo resultado = tituloService.sustituir(1L, MOTIVO, "aprobador1");

        assertEquals(EstadoTitulo.SUSTITUIDO, resultado.getEstado());
        verify(auditoriaService).registrarEvento(
                eq(AccionAuditoria.SUSTITUIR), eq("aprobador1"), any(), contains(MOTIVO));
    }

    @ParameterizedTest
    @EnumSource(value = EstadoTitulo.class, names = {"PENDIENTE", "RECHAZADO", "REVOCADO", "SUSTITUIDO"})
    void revocarYSustituir_desdeCualquierEstadoQueNoSeaAprobado_seRechaza(EstadoTitulo estado) {
        Titulo titulo = titulo(estado);

        assertThrows(IllegalStateException.class,
                () -> tituloService.revocar(1L, MOTIVO, "aprobador1"));
        assertThrows(IllegalStateException.class,
                () -> tituloService.sustituir(1L, MOTIVO, "aprobador1"));

        assertEquals(estado, titulo.getEstado());
        verify(tituloRepository, never()).save(any(Titulo.class));
        verify(auditoriaService, never()).registrarEvento(any(), anyString(), any(), anyString());
    }

    @Test
    void motivoMuyCortoOMuyLargoOVacio_seRechazaSinCambiarNada() {
        Titulo titulo = new Titulo();
        titulo.setEstado(EstadoTitulo.APROBADO);

        assertThrows(IllegalArgumentException.class,
                () -> tituloService.revocar(1L, "corto", "aprobador1"));
        assertThrows(IllegalArgumentException.class,
                () -> tituloService.revocar(1L, "          ", "aprobador1"));
        assertThrows(IllegalArgumentException.class,
                () -> tituloService.revocar(1L, null, "aprobador1"));
        assertThrows(IllegalArgumentException.class,
                () -> tituloService.sustituir(1L, "x".repeat(501), "aprobador1"));

        assertEquals(EstadoTitulo.APROBADO, titulo.getEstado());
        verify(tituloRepository, never()).save(any(Titulo.class));
    }

    @Test
    void motivoDeLosLimites_seAcepta() {
        assertEquals("x".repeat(10), TituloService.normalizarMotivo("x".repeat(10)));
        assertEquals(500, TituloService.normalizarMotivo("x".repeat(500)).length());
    }

    @Test
    void tituloInexistente_seRechaza() {
        when(tituloRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> tituloService.revocar(9L, MOTIVO, "aprobador1"));
    }

    @Test
    void usuarioVacio_seRechaza() {
        assertThrows(IllegalArgumentException.class,
                () -> tituloService.revocar(1L, MOTIVO, " "));
    }

    @Test
    void credencial_deUnRevocadoOSustituido_respondeIgualQueUnNoAprobado() {
        for (EstadoTitulo estado : new EstadoTitulo[] {EstadoTitulo.REVOCADO, EstadoTitulo.SUSTITUIDO}) {
            Titulo titulo = new Titulo();
            titulo.setEstado(estado);
            lenient().when(tituloRepository.findById(2L)).thenReturn(Optional.of(titulo));

            org.springframework.web.server.ResponseStatusException error = assertThrows(
                    org.springframework.web.server.ResponseStatusException.class,
                    () -> tituloService.generarCredencialPdf(2L));
            assertEquals(404, error.getStatusCode().value());
        }
    }
}
