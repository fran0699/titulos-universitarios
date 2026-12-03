package pa.edu.utp.titulos_universitarios.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import pa.edu.utp.titulos_universitarios.EstadoTitulo;
import pa.edu.utp.titulos_universitarios.HuellaIntegridad;
import pa.edu.utp.titulos_universitarios.Titulo;
import pa.edu.utp.titulos_universitarios.TituloRepository;
import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;

/** T-2.8.1 (HU-2.8, CA6). */
class HuellaIntegridadInitializerTest {

    private Titulo aprobado(String huella) {
        Titulo t = new Titulo();
        t.setIdentificador("abc-123");
        t.setNombreGraduado("Ana Pérez");
        t.setNombreTitulo("Licenciatura en Software");
        t.setGraduado(new Graduado(TipoDocumento.CEDULA, "8-123-456", "Ana Pérez"));
        t.setFechaRevision(LocalDateTime.of(2026, 11, 1, 10, 0));
        t.setEstado(EstadoTitulo.APROBADO);
        t.setHuellaIntegridad(huella);
        return t;
    }

    @Test
    void losAprobadosSinHuellaLaReciben_yLosQueYaLaTienenNoCambian() throws Exception {
        TituloRepository repo = mock(TituloRepository.class);
        Titulo sinHuella = aprobado(null);
        Titulo conHuella = aprobado("x".repeat(64));
        when(repo.findByEstado(EstadoTitulo.APROBADO)).thenReturn(List.of(sinHuella, conHuella));

        TransactionTemplate tx = new TransactionTemplate() {
            @Override
            public <T> T execute(org.springframework.transaction.support.TransactionCallback<T> action) {
                return action.doInTransaction(null);
            }
        };

        new HuellaIntegridadInitializer().completarHuellas(repo, tx).run();

        assertEquals(HuellaIntegridad.calcular(sinHuella), sinHuella.getHuellaIntegridad());
        assertEquals("x".repeat(64), conHuella.getHuellaIntegridad());
        verify(repo).save(sinHuella);
        verify(repo, never()).save(conHuella);
    }

    @Test
    void sinDatosDeEmisionNoSeInventaHuella() throws Exception {
        TituloRepository repo = mock(TituloRepository.class);
        Titulo incompleto = aprobado(null);
        incompleto.setIdentificador(null);
        when(repo.findByEstado(EstadoTitulo.APROBADO)).thenReturn(List.of(incompleto));

        TransactionTemplate tx = new TransactionTemplate() {
            @Override
            public <T> T execute(org.springframework.transaction.support.TransactionCallback<T> action) {
                return action.doInTransaction(null);
            }
        };

        new HuellaIntegridadInitializer().completarHuellas(repo, tx).run();

        assertNull(incompleto.getHuellaIntegridad());
    }
}
