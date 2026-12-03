
package pa.edu.utp.titulos_universitarios.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;

import pa.edu.utp.titulos_universitarios.entity.Rol;
import pa.edu.utp.titulos_universitarios.entity.Usuario;
import pa.edu.utp.titulos_universitarios.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    private static final String PASSWORD_VALIDA = "ClaveOficial123";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UsuarioMonitoreoInitializer usuarioMonitoreo;

    @Mock
    private Environment environment;

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void configurarCapturaDeLogs() {
        logger = (Logger) LoggerFactory.getLogger(DataInitializer.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        when(environment.acceptsProfiles(Profiles.of("demo")))
                .thenReturn(false);
    }

    @AfterEach
    void retirarCapturaDeLogs() {
        logger.detachAppender(appender);
        appender.stop();
    }

    private CommandLineRunner inicializador(
            String registradorUsuario,
            String registradorPassword,
            String aprobadorUsuario,
            String aprobadorPassword) {

        return new DataInitializer().initUsuarios(
                usuarioRepository,
                passwordEncoder,
                usuarioMonitoreo,
                environment,
                registradorUsuario,
                registradorPassword,
                aprobadorUsuario,
                aprobadorPassword);
    }

    @Test
    void creaUsuariosOficialesConVariablesValidas() throws Exception {
        when(usuarioRepository.findByUsername("registrador.oficial"))
                .thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername("aprobador.oficial"))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode(PASSWORD_VALIDA))
                .thenReturn("password-cifrada");

        inicializador(
                "registrador.oficial",
                PASSWORD_VALIDA,
                "aprobador.oficial",
                PASSWORD_VALIDA).run();

        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository, times(2)).save(captor.capture());

        assertEquals(2, captor.getAllValues().size());

        Usuario registrador = captor.getAllValues().get(0);
        assertEquals("registrador.oficial", registrador.getUsername());
        assertEquals("password-cifrada", registrador.getPassword());
        assertEquals(Rol.REGISTRADOR, registrador.getRol());

        Usuario aprobador = captor.getAllValues().get(1);
        assertEquals("aprobador.oficial", aprobador.getUsername());
        assertEquals("password-cifrada", aprobador.getPassword());
        assertEquals(Rol.APROBADOR, aprobador.getRol());

        verify(usuarioMonitoreo).crearSiNoExiste();
    }

    @Test
    void noCreaRegistradorCuandoFaltaElNombreDeUsuario() throws Exception {
        when(usuarioRepository.findByUsername("aprobador.oficial"))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode(PASSWORD_VALIDA))
                .thenReturn("password-cifrada");

        inicializador(
                "",
                PASSWORD_VALIDA,
                "aprobador.oficial",
                PASSWORD_VALIDA).run();

        assertTrue(mensajeContiene("TITULOS_REGISTRADOR_USUARIO"));

        verify(usuarioRepository, times(1)).save(any(Usuario.class));
        verify(usuarioMonitoreo).crearSiNoExiste();
    }

    @Test
    void noCreaRegistradorCuandoLaPasswordTieneMenosDe12Caracteres()
            throws Exception {

        when(usuarioRepository.findByUsername("aprobador.oficial"))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode(PASSWORD_VALIDA))
                .thenReturn("password-cifrada");

        inicializador(
                "registrador.oficial",
                "12345678901",
                "aprobador.oficial",
                PASSWORD_VALIDA).run();

        assertTrue(mensajeContiene("TITULOS_REGISTRADOR_PASSWORD"));
        assertTrue(mensajeContiene("12 caracteres"));

        verify(usuarioRepository, times(1)).save(any(Usuario.class));
    }

    @Test
    void noCreaUsuariosConNombresReservadosParaDemo() throws Exception {
        inicializador(
                "registrador1",
                PASSWORD_VALIDA,
                "aprobador1",
                PASSWORD_VALIDA).run();

        assertTrue(mensajeContiene("TITULOS_REGISTRADOR_USUARIO"));
        assertTrue(mensajeContiene("TITULOS_APROBADOR_USUARIO"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noSobrescribeUsuariosOficialesQueYaExisten() throws Exception {
        when(usuarioRepository.findByUsername("registrador.oficial"))
                .thenReturn(Optional.of(new Usuario()));
        when(usuarioRepository.findByUsername("aprobador.oficial"))
                .thenReturn(Optional.of(new Usuario()));

        inicializador(
                "registrador.oficial",
                PASSWORD_VALIDA,
                "aprobador.oficial",
                PASSWORD_VALIDA).run();

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(passwordEncoder, never()).encode(any(String.class));
    }

    @Test
    void aceptaUnaPasswordDeExactamente12Caracteres() throws Exception {
        String password = "123456789012";

        when(usuarioRepository.findByUsername("registrador.oficial"))
                .thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername("aprobador.oficial"))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode(password))
                .thenReturn("password-cifrada");

        inicializador(
                "registrador.oficial",
                password,
                "aprobador.oficial",
                password).run();

        verify(usuarioRepository, times(2)).save(any(Usuario.class));
    }

    private boolean mensajeContiene(String texto) {
        return appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .anyMatch(mensaje -> mensaje.contains(texto));
    }
}
