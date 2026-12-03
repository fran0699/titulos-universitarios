package pa.edu.utp.titulos_universitarios;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * T-4.9.2 (HU-4.9, CA5): la CSP ya no permite estilos ni scripts en linea, asi que
 * ninguna plantilla puede traerlos. Esta prueba recorre todas las plantillas y falla
 * si encuentra un atributo style (tambien th:style), una etiqueta style o un script
 * con codigo dentro. Un script con src y sin contenido si se permite.
 */
class PlantillasSinCodigoEnLineaTest {

    private static final Path PLANTILLAS = Path.of("src", "main", "resources", "templates");

    private static final Pattern ATRIBUTO_STYLE =
            Pattern.compile("<[^>]*\\s(th:)?style\\s*=", Pattern.CASE_INSENSITIVE);
    private static final Pattern ETIQUETA_STYLE =
            Pattern.compile("<style[\\s>]", Pattern.CASE_INSENSITIVE);
    private static final Pattern SCRIPT =
            Pattern.compile("<script[^>]*>(.*?)</script>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static List<Path> plantillas() throws IOException {
        try (Stream<Path> archivos = Files.walk(PLANTILLAS)) {
            return archivos.filter(p -> p.toString().endsWith(".html")).toList();
        }
    }

    @Test
    void hayPlantillasParaRevisar() throws IOException {
        assertFalse(plantillas().isEmpty(), "No se encontraron plantillas en " + PLANTILLAS);
    }

    @Test
    void ningunaPlantillaTieneEstilosNiScriptsEnLinea() throws IOException {
        List<String> hallazgos = new ArrayList<>();

        for (Path plantilla : plantillas()) {
            String html = Files.readString(plantilla, StandardCharsets.UTF_8);

            if (ATRIBUTO_STYLE.matcher(html).find()) {
                hallazgos.add(plantilla + ": atributo style");
            }
            if (ETIQUETA_STYLE.matcher(html).find()) {
                hallazgos.add(plantilla + ": etiqueta <style>");
            }
            Matcher script = SCRIPT.matcher(html);
            while (script.find()) {
                if (!script.group(1).isBlank()) {
                    hallazgos.add(plantilla + ": <script> con codigo dentro");
                }
            }
        }

        assertTrue(hallazgos.isEmpty(), "Codigo en linea que la CSP bloquea: " + hallazgos);
    }

    @Test
    void laPruebaDetectaUnAtributoStyle() {
        assertTrue(ATRIBUTO_STYLE.matcher("<p class=\"a\" style=\"margin:0\">").find());
        assertTrue(ATRIBUTO_STYLE.matcher("<p th:style=\"${x}\">").find());
        assertFalse(ATRIBUTO_STYLE.matcher("<link rel=\"stylesheet\" th:href=\"@{/css/titulos.css}\">").find());
    }
}
