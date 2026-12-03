package pa.edu.utp.titulos_universitarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** T-4.12.2 (HU-4.12): contadores del indicador de papel evitado. */
class IndicadorEcologicoTest {

    private MeterRegistry registro;
    private IndicadorEcologico indicador;

    @BeforeEach
    void crearIndicador() {
        registro = new SimpleMeterRegistry();
        indicador = new IndicadorEcologico(registro, 1, 2);
    }

    // Las series existen en 0 desde que arranca la aplicacion: se ven en /actuator/prometheus antes de usarla.
    @Test
    void losContadoresEmpiezanEnCero() {
        assertEquals(0, credenciales());
        assertEquals(0, verificaciones("valida"));
        assertEquals(0, verificaciones("no_encontrada"));
        assertEquals(0, hojas());
    }

    // CA1 y CA3: cada credencial suma 1 credencial y 1 hoja.
    @Test
    void cadaCredencialEmitidaSumaUnaCredencialYSuHoja() {
        indicador.registrarCredencialEmitida();
        indicador.registrarCredencialEmitida();

        assertEquals(2, credenciales());
        assertEquals(2, hojas());
    }

    // CA2 y CA3: una verificacion valida suma en "valida" y 2 hojas.
    @Test
    void unaVerificacionValidaSumaSuResultadoYDosHojas() {
        indicador.registrarVerificacion(true);

        assertEquals(1, verificaciones("valida"));
        assertEquals(0, verificaciones("no_encontrada"));
        assertEquals(2, hojas());
    }

    // CA2 y CA3: una verificacion no encontrada suma en "no_encontrada" y no suma hojas.
    @Test
    void unaVerificacionNoEncontradaNoSumaHojas() {
        indicador.registrarVerificacion(false);

        assertEquals(1, verificaciones("no_encontrada"));
        assertEquals(0, verificaciones("valida"));
        assertEquals(0, hojas());
    }

    // CA3: 3 credenciales, 2 verificaciones validas y 1 no encontrada = 3x1 + 2x2 = 7 hojas.
    @Test
    void lasHojasSumanCredencialesYVerificacionesValidas() {
        indicador.registrarCredencialEmitida();
        indicador.registrarCredencialEmitida();
        indicador.registrarCredencialEmitida();
        indicador.registrarVerificacion(true);
        indicador.registrarVerificacion(true);
        indicador.registrarVerificacion(false);

        assertEquals(7, hojas());
    }

    // CA4: sin propiedades, los factores son 1 y 2.
    @Test
    void sinPropiedadesLosFactoresSonUnoYDos() {
        new ApplicationContextRunner()
                .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
                .withUserConfiguration(IndicadorEcologico.class)
                .run(contexto -> {
                    contexto.getBean(IndicadorEcologico.class).registrarCredencialEmitida();
                    contexto.getBean(IndicadorEcologico.class).registrarVerificacion(true);

                    assertEquals(3, contexto.getBean(MeterRegistry.class)
                            .get(IndicadorEcologico.HOJAS).counter().count());
                });
    }

    // CA4: los factores se cambian con las propiedades, sin tocar el codigo.
    @Test
    void losFactoresSalenDeLasPropiedades() {
        new ApplicationContextRunner()
                .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
                .withUserConfiguration(IndicadorEcologico.class)
                .withPropertyValues(
                        "titulos.ecologico.hojas-por-credencial=4",
                        "titulos.ecologico.hojas-por-verificacion=5")
                .run(contexto -> {
                    contexto.getBean(IndicadorEcologico.class).registrarCredencialEmitida();
                    contexto.getBean(IndicadorEcologico.class).registrarVerificacion(true);

                    assertEquals(9, contexto.getBean(MeterRegistry.class)
                            .get(IndicadorEcologico.HOJAS).counter().count());
                });
    }

    @Test
    void unFactorNegativoSeRechaza() {
        assertThrows(IllegalArgumentException.class,
                () -> new IndicadorEcologico(new SimpleMeterRegistry(), -1, 2));
        assertThrows(IllegalArgumentException.class,
                () -> new IndicadorEcologico(new SimpleMeterRegistry(), 1, -2));
    }

    // CA6: la unica etiqueta es "resultado", sin datos personales ni codigos de verificacion.
    @Test
    void ningunaMetricaLlevaDatosPersonalesNiCodigos() {
        indicador.registrarCredencialEmitida();
        indicador.registrarVerificacion(true);
        indicador.registrarVerificacion(false);
        indicador.registrarVerificacionNoCoincide();

        for (Meter medidor : registro.getMeters()) {
            for (Tag etiqueta : medidor.getId().getTags()) {
                assertEquals(IndicadorEcologico.RESULTADO, etiqueta.getKey());
                assertTrue(Set.of("valida", "no_encontrada", "no_coincide")
                        .contains(etiqueta.getValue()));
            }
        }
    }

    // HU-2.8: una verificacion que no coincide con la emision se cuenta aparte y no suma hojas.
    @Test
    void verificacionQueNoCoincideSeCuentaSinSumarHojas() {
        double hojasAntes = registro.get(IndicadorEcologico.HOJAS).counter().count();

        indicador.registrarVerificacionNoCoincide();

        assertEquals(1, verificaciones("no_coincide"));
        assertEquals(0, verificaciones("valida"));
        assertEquals(0, verificaciones("no_encontrada"));
        assertEquals(hojasAntes, registro.get(IndicadorEcologico.HOJAS).counter().count());
    }

    private double credenciales() {
        return registro.get(IndicadorEcologico.CREDENCIALES).counter().count();
    }

    private double verificaciones(String resultado) {
        return registro.get(IndicadorEcologico.VERIFICACIONES)
                .tag(IndicadorEcologico.RESULTADO, resultado)
                .counter()
                .count();
    }

    private double hojas() {
        return registro.get(IndicadorEcologico.HOJAS).counter().count();
    }
}
