package pa.edu.utp.titulos_universitarios;

import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * T-3.5.1 (HU-3.5): verificacion en JSON para que otros sistemas (de un
 * empleador o de otra universidad) comprueben un titulo sin abrir una pagina.
 *
 * Reutiliza VerificacionService.consultar, igual que la pagina publica
 * /verificar/{codigo}: la misma validacion del codigo, solo titulos APROBADOS y
 * el documento enmascarado. Asi la API y la pagina siempre dicen lo mismo.
 *
 * Solo responde GET (cualquier otro metodo da 405) y no habilita CORS.
 */
@RestController
@RequestMapping("/api/verificar")
public class VerificacionApiController {

    private static final String NO_ENCONTRADO = "No encontrado \u00b7 Not found";

    private static final String REVOCADO = "Revocado \u00b7 Revoked";

    private static final String SUSTITUIDO = "Sustituido \u00b7 Replaced";

    private static final String PIDA_CREDENCIAL =
            "Pida al graduado la credencial vigente \u00b7 Ask the graduate for the current credential";

    private static final String NO_COINCIDE =
            "No coincide con la emisión · Does not match the issued record";

    private final VerificacionService verificacionService;

    public VerificacionApiController(VerificacionService verificacionService) {
        this.verificacionService = verificacionService;
    }

    @GetMapping(value = "/{codigo}", produces = "application/json;charset=UTF-8")
    public ResponseEntity<Object> verificar(@PathVariable String codigo) {
        Optional<ResultadoVerificacion> resultado =
                verificacionService.consultar(codigo);

        if (resultado.isEmpty()) {
            // El cuerpo no repite el codigo recibido: es igual para un codigo
            // mal escrito, inexistente, pendiente o rechazado.
            return responder(HttpStatus.NOT_FOUND,
                    new RespuestaError(false, NO_ENCONTRADO));
        }

        if (resultado.get().cambioDeEstado()) {
            // HU-3.2: sin motivo ni huella; solo el estado, los datos minimos y la fecha del cambio.
            return responder(HttpStatus.GONE, RespuestaCambioEstado.de(resultado.get()));
        }

        if (!resultado.get().coincide()) {
            // HU-2.8 / HU-3.5: los datos cambiaron despues de emitir. Sin datos
            // del titulo: solo valido:false y el mensaje.
            return responder(HttpStatus.CONFLICT,
                    new RespuestaError(false, NO_COINCIDE));
        }

        return responder(HttpStatus.OK, RespuestaTitulo.de(resultado.get()));
    }

    // La respuesta cambia con cada consulta (fecha de la consulta) y no debe
    // guardarse en cache ni indexarse.
    private static ResponseEntity<Object> responder(HttpStatus estado, Object cuerpo) {
        return ResponseEntity.status(estado)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Robots-Tag", "noindex")
                .body(cuerpo);
    }

    /** T-3.2.3 (HU-3.2): titulo revocado o sustituido (410). Nunca lleva el motivo. */
    public record RespuestaCambioEstado(
            boolean valido,
            String estado,
            String mensaje,
            String graduado,
            String tipoDocumento,
            String documentoEnmascarado,
            String titulo,
            String institucion,
            String fechaEmision,
            String codigo,
            String fechaCambio,
            String fechaConsulta) {

        static RespuestaCambioEstado de(ResultadoVerificacion resultado) {
            boolean revocado = ResultadoVerificacion.REVOCADO.equals(resultado.estado());
            return new RespuestaCambioEstado(
                    false,
                    resultado.estado(),
                    revocado ? REVOCADO : SUSTITUIDO + " \u2014 " + PIDA_CREDENCIAL,
                    resultado.graduado(),
                    resultado.tipoDocumento(),
                    resultado.documentoEnmascarado(),
                    resultado.titulo(),
                    resultado.institucion(),
                    resultado.fechaEmisionIso(),
                    resultado.codigo(),
                    resultado.fechaCambioIso(),
                    resultado.fechaConsultaIso());
        }
    }

    /** Respuesta cuando el titulo no existe o no esta aprobado (404). */
    public record RespuestaError(boolean valido, String mensaje) {
    }

    /** Respuesta de un titulo aprobado (200): solo los datos minimos. */
    public record RespuestaTitulo(
            boolean valido,
            String graduado,
            String tipoDocumento,
            String documentoEnmascarado,
            String titulo,
            String institucion,
            String fechaEmision,
            String codigo,
            String fechaConsulta,
            String huella) {

        static RespuestaTitulo de(ResultadoVerificacion resultado) {
            return new RespuestaTitulo(
                    true,
                    resultado.graduado(),
                    resultado.tipoDocumento(),
                    resultado.documentoEnmascarado(),
                    resultado.titulo(),
                    resultado.institucion(),
                    resultado.fechaEmisionIso(),
                    resultado.codigo(),
                    resultado.fechaConsultaIso(),
                    // Acuerdo HU-2.8/HU-3.5: los 64 caracteres, sin espacios.
                    resultado.huella().replace(" ", ""));
        }
    }
}
