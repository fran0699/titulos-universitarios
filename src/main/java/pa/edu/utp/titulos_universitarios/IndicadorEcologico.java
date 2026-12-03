package pa.edu.utp.titulos_universitarios;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * T-4.12.1 (HU-4.12): indicador de papel evitado.
 *
 * Cuenta las credenciales PDF emitidas y las verificaciones en linea, y suma las
 * hojas de papel que evitan. Los factores son una estimacion del equipo y se
 * cambian en application.properties sin tocar el codigo. Ninguna metrica lleva
 * datos personales ni codigos de verificacion: la unica etiqueta es "resultado".
 *
 * En /actuator/prometheus se publican como titulos_credenciales_emitidas_total,
 * titulos_verificaciones_total{resultado="valida"|"no_encontrada"|"no_coincide"} y
 * titulos_papel_evitado_hojas_total.
 */
@Component
public class IndicadorEcologico {

    static final String CREDENCIALES = "titulos.credenciales.emitidas";
    static final String VERIFICACIONES = "titulos.verificaciones";
    static final String HOJAS = "titulos.papel.evitado.hojas";
    static final String RESULTADO = "resultado";

    private final Counter credencialesEmitidas;
    private final Counter verificacionesValidas;
    private final Counter verificacionesNoEncontradas;
    private final Counter verificacionesNoCoinciden;
    private final Counter hojasEvitadas;
    private final double hojasPorCredencial;
    private final double hojasPorVerificacion;

    public IndicadorEcologico(
            MeterRegistry registro,
            @Value("${titulos.ecologico.hojas-por-credencial:1}") double hojasPorCredencial,
            @Value("${titulos.ecologico.hojas-por-verificacion:2}") double hojasPorVerificacion) {
        if (hojasPorCredencial < 0 || hojasPorVerificacion < 0) {
            throw new IllegalArgumentException("Los factores de hojas evitadas no pueden ser negativos.");
        }
        this.hojasPorCredencial = hojasPorCredencial;
        this.hojasPorVerificacion = hojasPorVerificacion;
        this.credencialesEmitidas = Counter.builder(CREDENCIALES)
                .description("Credenciales PDF generadas con exito")
                .register(registro);
        this.verificacionesValidas = contadorDeVerificaciones(registro, "valida");
        this.verificacionesNoEncontradas = contadorDeVerificaciones(registro, "no_encontrada");
        this.verificacionesNoCoinciden = contadorDeVerificaciones(registro, "no_coincide");
        this.hojasEvitadas = Counter.builder(HOJAS)
                .description("Hojas de papel evitadas por credenciales emitidas y verificaciones validas (estimacion)")
                .register(registro);
    }

    private static Counter contadorDeVerificaciones(MeterRegistry registro, String resultado) {
        return Counter.builder(VERIFICACIONES)
                .description("Consultas de verificacion de titulos")
                .tag(RESULTADO, resultado)
                .register(registro);
    }

    /** CA1 y CA3: una credencial PDF generada con exito suma 1 credencial y sus hojas. */
    public void registrarCredencialEmitida() {
        credencialesEmitidas.increment();
        hojasEvitadas.increment(hojasPorCredencial);
    }

    /** HU-2.8: la huella no coincide con la emision; cuenta la consulta sin sumar hojas. */
    public void registrarVerificacionNoCoincide() {
        verificacionesNoCoinciden.increment();
    }

    /** CA2 y CA3: una consulta de verificacion; solo la valida suma hojas. */
    public void registrarVerificacion(boolean valida) {
        if (valida) {
            verificacionesValidas.increment();
            hojasEvitadas.increment(hojasPorVerificacion);
        } else {
            verificacionesNoEncontradas.increment();
        }
    }
}
