package pa.edu.utp.titulos_universitarios;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;

class HuellaIntegridadTest {

    private Titulo titulo() {
        Titulo t = new Titulo();
        t.setIdentificador("abc-123");
        t.setNombreGraduado("Ana Pérez");
        t.setNombreTitulo("Licenciatura en Software");
        t.setGraduado(new Graduado(TipoDocumento.CEDULA, "8-123-456", "Ana Pérez"));
        t.setFechaRevision(LocalDateTime.of(2026, 11, 1, 10, 0));
        return t;
    }

    @Test
    void esDeterministaYTiene64HexMinusculas() {
        String h = HuellaIntegridad.calcular(titulo());
        assertEquals(h, HuellaIntegridad.calcular(titulo()));
        assertTrue(h.matches("[0-9a-f]{64}"));
    }

    @Test
    void cambiarUnaLetraEnCualquieraDeLosCincoDatosCambiaLaHuella() {
        String base = HuellaIntegridad.calcular(titulo());
        Stream<Consumer<Titulo>> cambios = Stream.of(
                t -> t.setIdentificador("abc-124"),
                t -> t.getGraduado().setNumeroDocumento("8-123-457"),
                t -> t.getGraduado().setTipoDocumento(TipoDocumento.PASAPORTE),
                t -> t.setNombreGraduado("Ana Perez"),
                t -> t.setNombreTitulo("Licenciatura en Softwar"),
                t -> t.setFechaRevision(LocalDateTime.of(2026, 11, 2, 10, 0)));
        cambios.forEach(c -> {
            Titulo t = titulo();
            c.accept(t);
            assertNotEquals(base, HuellaIntegridad.calcular(t));
        });
    }

    @Test
    void tildeEnUnoODosCodepointsDaLaMismaHuella() {
        Titulo a = titulo();
        Titulo b = titulo();
        a.setNombreGraduado("Ana Pérez");
        b.setNombreGraduado("Ana Pérez");
        assertEquals(HuellaIntegridad.calcular(a), HuellaIntegridad.calcular(b));
    }

    @Test
    void sinAlgunDatoNoHayHuella() {
        Titulo t = titulo();
        t.setIdentificador(null);
        assertNull(HuellaIntegridad.calcular(t));
    }

    @Test
    void formatearEnOchoGruposDeOcho() {
        String f = HuellaIntegridad.formatear(HuellaIntegridad.calcular(titulo()));
        assertTrue(f.matches("([0-9a-f]{8} ){7}[0-9a-f]{8}"));
    }
}
