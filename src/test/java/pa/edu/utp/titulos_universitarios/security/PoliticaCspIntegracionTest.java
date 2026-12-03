
package pa.edu.utp.titulos_universitarios.security;

import pa.edu.utp.titulos_universitarios.HuellaIntegridad;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import pa.edu.utp.titulos_universitarios.Titulo;
import pa.edu.utp.titulos_universitarios.TituloRepository;
import pa.edu.utp.titulos_universitarios.EstadoTitulo;
import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
import pa.edu.utp.titulos_universitarios.repository.GraduadoRepository;

/**
 * T-4.9.2 (HU-4.9): verifica la política de seguridad
 * de contenido en las cadenas de seguridad web y Actuator.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PoliticaCspIntegracionTest {

    private static final String CABECERA_CSP =
            "Content-Security-Policy";

    private static final String CSP_ESPERADA =
            "default-src 'self'; "
                    + "script-src 'self'; "
                    + "style-src 'self'; "
                    + "img-src 'self' data:; "
                    + "object-src 'none'; "
                    + "form-action 'self'; "
                    + "frame-ancestors 'none'; "
                    + "base-uri 'self'";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TituloRepository tituloRepository;

    @Autowired
    private GraduadoRepository graduadoRepository;

    /**
     * Crea un título temporal para las pruebas de CSP
     * en rutas que requieren registros existentes.
     */
    private Titulo crearTituloDePrueba(
            String documento, EstadoTitulo estado) {

        Graduado graduado = graduadoRepository.save(
                new Graduado(
                        TipoDocumento.CEDULA,
                        documento,
                        "Graduado Prueba CSP"));

        Titulo titulo = new Titulo();

        titulo.setNombreGraduado("Graduado Prueba CSP");
        titulo.setNombreTitulo(
                "Licenciatura en Ingenieria de Software");
        titulo.setFechaRegistro(LocalDate.of(2026, 10, 1));
        titulo.setEstado(estado);
        titulo.setGraduado(graduado);

        if (estado == EstadoTitulo.APROBADO) {
            titulo.setIdentificador(UUID.randomUUID().toString());
            titulo.setFechaRevision(
                    LocalDateTime.of(2026, 10, 10, 9, 0));
            titulo.setRevisadoPor("aprobador1");
        }

        return tituloRepository.saveAndFlush(titulo);
    }

    // CA1: no se permiten estilos ni scripts inseguros.
    @Test
    void cspNoPermiteCodigoInlineNiUnsafeEval() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string(CABECERA_CSP,
                        containsString("style-src 'self'")))
                .andExpect(header().string(CABECERA_CSP,
                        not(containsString("unsafe-inline"))))
                .andExpect(header().string(CABECERA_CSP,
                        not(containsString("unsafe-eval"))));
    }

    // CA2: directivas adicionales de seguridad.
    @Test
    void cspBloqueaObjetosYRestringeFormularios() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string(CABECERA_CSP,
                        containsString("object-src 'none'")))
                .andExpect(header().string(CABECERA_CSP,
                        containsString("form-action 'self'")));
    }

    // CA1 y CA2: política completa en la página de inicio de sesión.
    @Test
    void loginContieneLaPoliticaCspCompleta() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la página pública de verificación.
    @Test
    void verificacionPublicaContieneLaMismaCsp() throws Exception {
        mockMvc.perform(get("/verificar"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la pantalla autenticada del registrador.
    @Test
    void pantallaRegistradorContieneLaMismaCsp() throws Exception {
        mockMvc.perform(get("/titulos")
                        .with(user("registrador1")
                                .roles("REGISTRADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la pantalla autenticada del aprobador.
    @Test
    void pantallaAprobadorContieneLaMismaCsp() throws Exception {
        mockMvc.perform(get("/titulos")
                        .with(user("aprobador1")
                                .roles("APROBADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la pantalla de auditoría.
    @Test
    void auditoriaContieneLaMismaCsp() throws Exception {
        mockMvc.perform(get("/auditoria")
                        .with(user("aprobador1")
                                .roles("APROBADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CA3: misma política en la cadena de seguridad de Actuator.
    @Test
    void actuatorContieneLaMismaCsp() throws Exception {
        mockMvc.perform(get("/actuator/health")
                        .with(user("prometheus")
                                .roles("MONITOREO")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // La CSP también se aplica cuando se deniega el acceso.
    @Test
    void accesoDenegadoConservaLaCsp() throws Exception {
        mockMvc.perform(get("/auditoria")
                        .with(user("registrador1")
                                .roles("REGISTRADOR")))
                .andExpect(status().isForbidden())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la ruta principal del sistema.
    @Test
    void inicioContieneLaMismaCsp() throws Exception {
        mockMvc.perform(get("/")
                        .with(user("registrador1")
                                .roles("REGISTRADOR")))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en el formulario de registro de títulos.
    @Test
    void formularioNuevoTituloContieneLaMismaCsp() throws Exception {
        mockMvc.perform(get("/titulos/nuevo")
                        .with(user("registrador1")
                                .roles("REGISTRADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CA4: CSP en la bandeja de títulos pendientes.
    @Test
    void bandejaPendientesContieneLaMismaCsp() throws Exception {
        mockMvc.perform(get("/titulos/pendientes")
                        .with(user("aprobador1")
                                .roles("APROBADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la pantalla de detalle de un título.
    @Test
    @Transactional
    void detalleTituloContieneLaMismaCsp() throws Exception {

        Titulo titulo = crearTituloDePrueba(
                "8-949-101", EstadoTitulo.APROBADO);

        mockMvc.perform(get("/titulos/{id}", titulo.getId())
                        .with(user("registrador1")
                                .roles("REGISTRADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la pantalla de confirmación de rechazo.
    @Test
    @Transactional
    void confirmacionRechazoContieneLaMismaCsp() throws Exception {

        Titulo titulo = crearTituloDePrueba(
                "8-949-102", EstadoTitulo.PENDIENTE);

        mockMvc.perform(get("/titulos/{id}/rechazar", titulo.getId())
                        .with(user("aprobador1")
                                .roles("APROBADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la descarga de la credencial PDF.
    @Test
    @Transactional
    void descargaCredencialContieneLaMismaCsp() throws Exception {

        Titulo titulo = crearTituloDePrueba(
                "8-949-103", EstadoTitulo.APROBADO);

        mockMvc.perform(get("/titulos/{id}/credencial", titulo.getId())
                        .with(user("aprobador1")
                                .roles("APROBADOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en el resultado de verificación pública válido.
    @Test
    @Transactional
    void verificacionValidaContieneLaMismaCsp() throws Exception {

        Titulo titulo = crearTituloDePrueba(
                "8-949-104", EstadoTitulo.APROBADO);

        mockMvc.perform(get("/verificar/{codigo}",
                        titulo.getIdentificador()))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en el resultado de verificación no encontrado.
    @Test
    void verificacionNoEncontradaContieneLaMismaCsp() throws Exception {

        mockMvc.perform(get("/verificar/{codigo}",
                        UUID.randomUUID().toString()))
                .andExpect(status().isNotFound())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la respuesta válida de la API pública.
    @Test
    @Transactional
    void apiVerificacionValidaContieneLaMismaCsp() throws Exception {

        Titulo titulo = crearTituloDePrueba(
                "8-949-105", EstadoTitulo.APROBADO);

        titulo.setHuellaIntegridad(
                HuellaIntegridad.calcular(titulo));

        tituloRepository.saveAndFlush(titulo);

        mockMvc.perform(get("/api/verificar/{codigo}",
                        titulo.getIdentificador()))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en la respuesta 404 de la API pública.
    @Test
    void apiVerificacionNoEncontradaContieneLaMismaCsp()
            throws Exception {

        mockMvc.perform(get("/api/verificar/{codigo}",
                        UUID.randomUUID().toString()))
                .andExpect(status().isNotFound())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP cuando los datos no coinciden con la huella de integridad.
    @Test
    @Transactional
    void apiVerificacionNoCoincideContieneLaMismaCsp()
            throws Exception {

        Titulo titulo = crearTituloDePrueba(
                "8-949-106", EstadoTitulo.APROBADO);

        // Generar y guardar la huella original.
        titulo.setHuellaIntegridad(
                HuellaIntegridad.calcular(titulo));

        tituloRepository.saveAndFlush(titulo);

        // Simular una modificación posterior a la emisión.
        titulo.setNombreGraduado("Graduado Modificado CSP");

        tituloRepository.saveAndFlush(titulo);

        // Comprobar que el conflicto conserva la política CSP.
        mockMvc.perform(get("/api/verificar/{codigo}",
                        titulo.getIdentificador()))
                .andExpect(status().isConflict())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }


    // CA3: CSP en el endpoint de métricas.
    @Test
    void actuatorMetricsContieneLaMismaCsp() throws Exception {

        mockMvc.perform(get("/actuator/metrics")
                        .with(user("prometheus")
                                .roles("MONITOREO")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CA3: CSP en el endpoint de información.
    @Test
    void actuatorInfoContieneLaMismaCsp() throws Exception {

        mockMvc.perform(get("/actuator/info")
                        .with(user("prometheus")
                                .roles("MONITOREO")))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en Actuator cuando no existe autenticación.
    @Test
    void actuatorSinAutenticacionConservaLaCsp()
            throws Exception {

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }

    // CSP en Actuator cuando el usuario no tiene permisos.
    @Test
    void actuatorAccesoDenegadoConservaLaCsp()
            throws Exception {

        mockMvc.perform(get("/actuator/health")
                        .with(user("registrador1")
                                .roles("REGISTRADOR")))
                .andExpect(status().isForbidden())
                .andExpect(header().string(
                        CABECERA_CSP, CSP_ESPERADA));
    }








}
