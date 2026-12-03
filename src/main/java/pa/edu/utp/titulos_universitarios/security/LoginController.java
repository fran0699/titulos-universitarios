
package pa.edu.utp.titulos_universitarios.security;

import java.util.Map;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import pa.edu.utp.titulos_universitarios.VerificacionService;

/**
 * T-1.5.1 (HU-1.5): página de inicio de sesión propia.
 *
 * Modo demostración (HU-4.6): solo con el perfil "demo" se muestran
 * la franja y los botones de acceso rápido.
 */
@Controller
public class LoginController {

    private static final String CLAVE_DEMO = "clave1234";

    /** Clave del enlace -> nombre de usuario de demostración. */
    private static final Map<String, String> USUARIOS_DEMO = Map.of(
            "registrador", "registrador1",
            "aprobador", "aprobador1");

    private final VerificacionService verificacionService;
    private final Environment environment;

    public LoginController(
            VerificacionService verificacionService,
            Environment environment) {
        this.verificacionService = verificacionService;
        this.environment = environment;
    }

    @GetMapping("/login")
    public String login(
            @RequestParam(name = "error", required = false) String error,
            @RequestParam(name = "logout", required = false) String logout,
            @RequestParam(name = "demo", required = false) String demoUsuario,
            Model model) {

        model.addAttribute("institucion", verificacionService.getInstitucion());
        model.addAttribute("credencialesIncorrectas", error != null);
        model.addAttribute("sesionCerrada", logout != null);

        boolean demo = environment.acceptsProfiles(Profiles.of("demo"));
        model.addAttribute("demo", demo);

        if (demo && demoUsuario != null
                && USUARIOS_DEMO.containsKey(demoUsuario)) {
            model.addAttribute("usuarioDemo", USUARIOS_DEMO.get(demoUsuario));
            model.addAttribute("claveDemo", CLAVE_DEMO);
        }

        return "login";
    }
}
