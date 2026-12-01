
package pa.edu.utp.titulos_universitarios.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;

import pa.edu.utp.titulos_universitarios.entity.Usuario;
import pa.edu.utp.titulos_universitarios.entity.Rol;
import pa.edu.utp.titulos_universitarios.repository.UsuarioRepository;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final String USUARIO_REGISTRADOR_DEMO = "registrador1";
    private static final String USUARIO_APROBADOR_DEMO = "aprobador1";
    private static final String CLAVE_DEMO = "clave1234";
    private static final int LONGITUD_MINIMA_PASSWORD = 12;

    @Bean
    public CommandLineRunner initUsuarios(
            UsuarioRepository repo,
            PasswordEncoder encoder,
            UsuarioMonitoreoInitializer usuarioMonitoreo,
            Environment environment,
            @Value("${titulos.inicial.registrador.usuario:}") String registradorUsuario,
            @Value("${titulos.inicial.registrador.password:}") String registradorPassword,
            @Value("${titulos.inicial.aprobador.usuario:}") String aprobadorUsuario,
            @Value("${titulos.inicial.aprobador.password:}") String aprobadorPassword) {

        return args -> {
            if (environment.acceptsProfiles(Profiles.of("demo"))) {
                crearUsuarioSiNoExiste(
                        repo, encoder,
                        USUARIO_REGISTRADOR_DEMO, CLAVE_DEMO, Rol.REGISTRADOR);

                crearUsuarioSiNoExiste(
                        repo, encoder,
                        USUARIO_APROBADOR_DEMO, CLAVE_DEMO, Rol.APROBADOR);
            } else {
                repo.deleteByUsername(USUARIO_REGISTRADOR_DEMO);
                repo.deleteByUsername(USUARIO_APROBADOR_DEMO);

                crearUsuarioOficial(
                        repo, encoder,
                        registradorUsuario, registradorPassword,
                        "TITULOS_REGISTRADOR_USUARIO",
                        "TITULOS_REGISTRADOR_PASSWORD",
                        Rol.REGISTRADOR);

                crearUsuarioOficial(
                        repo, encoder,
                        aprobadorUsuario, aprobadorPassword,
                        "TITULOS_APROBADOR_USUARIO",
                        "TITULOS_APROBADOR_PASSWORD",
                        Rol.APROBADOR);
            }

            // El usuario técnico de Prometheus se conserva en ambos perfiles.
            usuarioMonitoreo.crearSiNoExiste();
        };
    }

    private void crearUsuarioSiNoExiste(
            UsuarioRepository repo,
            PasswordEncoder encoder,
            String username,
            String password,
            Rol rol) {

        if (repo.findByUsername(username).isPresent()) {
            return;
        }

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword(encoder.encode(password));
        usuario.setRol(rol);
        repo.save(usuario);

        log.info("Usuario '{}' creado para el modo demostración.", username);
    }

    private void crearUsuarioOficial(
            UsuarioRepository repo,
            PasswordEncoder encoder,
            String username,
            String password,
            String variableUsuario,
            String variablePassword,
            Rol rol) {

        if (username == null || username.isBlank()) {
            log.warn("No se creó el usuario inicial: revise la variable de entorno {}.",
                    variableUsuario);
            return;
        }

        if (password == null || password.length() < LONGITUD_MINIMA_PASSWORD) {
            log.warn("No se creó el usuario '{}': revise la variable de entorno {}. "
                    + "La contraseña debe tener al menos {} caracteres.",
                    username, variablePassword, LONGITUD_MINIMA_PASSWORD);
            return;
        }

        if (USUARIO_REGISTRADOR_DEMO.equals(username)
                || USUARIO_APROBADOR_DEMO.equals(username)) {
            log.warn("No se creó el usuario inicial: {} no puede utilizar los nombres "
                    + "reservados para demostración. Revise {}.",
                    username, variableUsuario);
            return;
        }

        if (repo.findByUsername(username).isPresent()) {
            return;
        }

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword(encoder.encode(password));
        usuario.setRol(rol);
        repo.save(usuario);

        log.info("Usuario inicial '{}' creado con el rol {}.", username, rol);
    }
}
