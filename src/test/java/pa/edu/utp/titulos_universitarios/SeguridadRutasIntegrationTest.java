
package pa.edu.utp.titulos_universitarios;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
import pa.edu.utp.titulos_universitarios.repository.GraduadoRepository;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * HU-4.8: Pruebas de acceso por rol y cabeceras de seguridad.
 *
 * T-4.8.1: Matriz de acceso, CSRF y HTTP Basic.
 * T-4.8.2: Cabeceras de seguridad.
 */
@SpringBootTest(properties = {
        "titulos.monitoreo.password=MonitoreoTestHU48",
        "management.prometheus.metrics.export.enabled=true"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SeguridadRutasIntegrationTest {

    private static final String CLAVE_MONITOREO =
            "MonitoreoTestHU48";

    private static final String MOTIVO =
            "Motivo valido para prueba de seguridad";

    private static final String CSP =
            "default-src 'self'; script-src 'self'; "
                    + "style-src 'self'; "
                    + "img-src 'self' data:; object-src 'none'; form-action 'self'; "
                    + "frame-ancestors 'none'; base-uri 'self'";

    private static final String REFERRER_POLICY =
            "strict-origin-when-cross-origin";

    private static final String PERMISSIONS_POLICY =
            "geolocation=(), camera=(), microphone=(), payment=()";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TituloRepository tituloRepository;

    @Autowired
    private GraduadoRepository graduadoRepository;

    private Long aprobadoId;
    private Long pendienteId;

    @BeforeEach
    void prepararDatos() {
        aprobadoId = crearTitulo(
                "8-481-101", EstadoTitulo.APROBADO);

        pendienteId = crearTitulo(
                "8-481-102", EstadoTitulo.PENDIENTE);
    }

    private Long crearTitulo(
            String documento, EstadoTitulo estado) {

        Graduado graduado = graduadoRepository.save(
                new Graduado(
                        TipoDocumento.CEDULA,
                        documento,
                        "Ana Perez"));

        Titulo titulo = new Titulo(
                "Ana Perez",
                "Licenciatura en Desarrollo de Software",
                LocalDate.now());

        titulo.setGraduado(graduado);
        titulo.setEstado(estado);

        if (estado == EstadoTitulo.APROBADO) {
            titulo.setIdentificador(UUID.randomUUID().toString());
            titulo.setRevisadoPor("aprobador1");
            titulo.setFechaRevision(LocalDateTime.now());
        }

        return tituloRepository.save(titulo).getId();
    }

    // T-4.8.1: Matriz de acceso por roles.
    // Orden: REGISTRADOR, APROBADOR, MONITOREO, SIN_SESION.

    static Stream<Arguments> matrizAcceso() {
        return Stream.of(
                Arguments.of("GET", "/", 302, 302, 403, 302),
                Arguments.of("GET", "/titulos", 200, 200, 403, 302),
                Arguments.of("GET", "/titulos/nuevo", 200, 403, 403, 302),
                Arguments.of("POST", "/titulos/nuevo", 200, 403, 403, 302),
                Arguments.of("GET", "/titulos/pendientes", 403, 200, 403, 302),

                Arguments.of("POST", "/titulos/{pendiente}/aprobar", 403, 302, 403, 302),
                Arguments.of("POST", "/titulos/{pendiente}/rechazar", 403, 302, 403, 302),

                Arguments.of("GET", "/titulos/{pendiente}/rechazar", 403, 200, 403, 302),
                Arguments.of("GET", "/titulos/{aprobado}/revocar", 403, 200, 403, 302),
                Arguments.of("GET", "/titulos/{aprobado}/sustituir", 403, 200, 403, 302),

                Arguments.of("POST", "/titulos/{aprobado}/revocar", 403, 302, 403, 302),
                Arguments.of("POST", "/titulos/{aprobado}/sustituir", 403, 302, 403, 302),

                Arguments.of("GET", "/titulos/{aprobado}/credencial", 200, 200, 403, 302),
                Arguments.of("GET", "/titulos/{aprobado}", 200, 200, 403, 302),

                Arguments.of("GET", "/auditoria", 403, 200, 403, 302),

                Arguments.of("GET", "/actuator/health", 403, 403, 200, 401),
                Arguments.of("GET", "/actuator/info", 403, 403, 200, 401),
                Arguments.of("GET", "/actuator/metrics", 403, 403, 200, 401),
                Arguments.of("GET", "/actuator/prometheus", 403, 403, 200, 401),

                Arguments.of("GET", "/verificar", 200, 200, 200, 200),
                Arguments.of("GET", "/verificar/{codigo}", 404, 404, 404, 404),
                Arguments.of("GET", "/api/verificar/{codigo}", 404, 404, 404, 404),

                Arguments.of("GET", "/login", 200, 200, 200, 200),
                Arguments.of("GET", "/error", 500, 500, 500, 500),
                Arguments.of("GET", "/favicon.ico", 200, 200, 200, 200),
                Arguments.of("GET", "/css/verificacion.css", 200, 200, 200, 200),
                Arguments.of("GET", "/css/titulos.css", 200, 200, 200, 200)

        ).flatMap(fila -> {
            Object[] datos = fila.get();

            return Stream.of(
                    Arguments.of(datos[0], datos[1], "REGISTRADOR", datos[2]),
                    Arguments.of(datos[0], datos[1], "APROBADOR", datos[3]),
                    Arguments.of(datos[0], datos[1], "MONITOREO", datos[4]),
                    Arguments.of(datos[0], datos[1], "SIN_SESION", datos[5])
            );
        });
    }

    private String resolverRuta(String ruta) {
        return ruta
                .replace("{aprobado}", aprobadoId.toString())
                .replace("{pendiente}", pendienteId.toString())
                .replace(
                        "{codigo}",
                        "00000000-0000-0000-0000-000000000000");
    }

    private MockHttpServletRequestBuilder autenticar(
            MockHttpServletRequestBuilder solicitud,
            String ruta,
            String rol) {

        if ("SIN_SESION".equals(rol)) {
            return solicitud;
        }

        if ("MONITOREO".equals(rol)
                && ruta.startsWith("/actuator/")) {

            return solicitud.with(
                    httpBasic("prometheus", CLAVE_MONITOREO));
        }

        return solicitud.with(
                user("usuario-prueba").roles(rol));
    }

    // CA1 y CA5: comprobar todas las combinaciones
    // de rutas y perfiles de acceso.

    @ParameterizedTest(name = "{0} {1} - {2} - HTTP {3}")
    @MethodSource("matrizAcceso")
    void debeRespetarAccesoPorRol(
            String metodo,
            String ruta,
            String rol,
            int esperado) throws Exception {

        String url = resolverRuta(ruta);

        MockHttpServletRequestBuilder solicitud =
                "POST".equals(metodo)
                        ? post(url).with(csrf()).param("motivo", MOTIVO)
                        : get(url);

        autenticar(solicitud, url, rol);

        ResultActions resultado = mockMvc.perform(solicitud)
                .andExpect(status().is(esperado));

        if ("SIN_SESION".equals(rol) && esperado == 302) {
            resultado.andExpect(redirectedUrl("/login"));
        }

        // La API publica responde en JSON, incluso
        // cuando el codigo consultado no existe.
        if (ruta.startsWith("/api/verificar/")) {
            resultado.andExpect(
                    content().contentTypeCompatibleWith(
                            MediaType.APPLICATION_JSON));
        }

        // La pagina de inicio redirige a la lista
        // cuando el usuario tiene acceso autorizado.
        if ("/".equals(ruta)
                && ("REGISTRADOR".equals(rol)
                || "APROBADOR".equals(rol))) {

            resultado.andExpect(redirectedUrl("/titulos"));
        }
    }

    // CA2: proteccion CSRF en las rutas POST.

    static Stream<Arguments> rutasPost() {
        return Stream.of(
                Arguments.of("/titulos/nuevo", "REGISTRADOR"),
                Arguments.of("/titulos/{pendiente}/aprobar", "APROBADOR"),
                Arguments.of("/titulos/{pendiente}/rechazar", "APROBADOR"),
                Arguments.of("/titulos/{aprobado}/revocar", "APROBADOR"),
                Arguments.of("/titulos/{aprobado}/sustituir", "APROBADOR")
        );
    }

    @ParameterizedTest(name = "POST sin CSRF: {0} - {1}")
    @MethodSource("rutasPost")
    void debeRechazarPostSinCsrf(
            String ruta,
            String rol) throws Exception {

        mockMvc.perform(post(resolverRuta(ruta))
                        .param("motivo", MOTIVO)
                        .with(user("usuario-prueba").roles(rol)))
                .andExpect(status().isForbidden());
    }

    // CA3: HTTP Basic no permite acceder a pantallas.

    @ParameterizedTest(name = "HTTP Basic en pantalla: {0}")
    @ValueSource(strings = {
            "/",
            "/titulos",
            "/titulos/nuevo",
            "/titulos/pendientes",
            "/auditoria"
    })
    void httpBasicNoDebePermitirAccesoAPantallas(
            String ruta) throws Exception {

        mockMvc.perform(get(ruta)
                        .with(httpBasic(
                                "prometheus", CLAVE_MONITOREO)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    // T-4.8.2: CA4 - Cabeceras de seguridad.
    // Se comprueban en una pantalla privada,
    // una pagina publica y un endpoint de Actuator.

    @ParameterizedTest(name = "Cabeceras de seguridad: {0}")
    @ValueSource(strings = {
            "/titulos",
            "/verificar",
            "/actuator/health"
    })
    void debeIncluirCabecerasDeSeguridad(
            String ruta) throws Exception {

        MockHttpServletRequestBuilder solicitud = get(ruta);

        if ("/titulos".equals(ruta)) {
            solicitud.with(
                    user("registrador1").roles("REGISTRADOR"));

        } else if (ruta.startsWith("/actuator/")) {
            solicitud.with(
                    httpBasic("prometheus", CLAVE_MONITOREO));
        }

        mockMvc.perform(solicitud)
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Content-Security-Policy", CSP))
                .andExpect(header().string(
                        "Referrer-Policy", REFERRER_POLICY))
                .andExpect(header().string(
                        "Permissions-Policy", PERMISSIONS_POLICY))
                .andExpect(header().string(
                        "X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(
                        "X-Frame-Options", "DENY"));
    }
}
