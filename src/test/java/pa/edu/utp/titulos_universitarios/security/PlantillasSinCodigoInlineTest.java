package pa.edu.utp.titulos_universitarios.security;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlantillasSinCodigoInlineTest {

    private static final Path PLANTILLAS =
            Path.of("src/main/resources/templates");

    private static final Pattern ATRIBUTO_STYLE =
            Pattern.compile("(?i)\\bstyle\\s*=");

    private static final Pattern ETIQUETA_STYLE =
            Pattern.compile("(?i)<style\\b");

    private static final Pattern SCRIPT_INLINE =
            Pattern.compile("(?is)<script\\b[^>]*>\\s*\\S.*?</script\\s*>");

    /**
     * T-4.9.2 (HU-4.9, CA5): verifica que las plantillas
     * no contengan estilos ni scripts en línea.
     */
    @Test
    void plantillasSinEstilosNiScriptsInline() throws IOException {

        assertTrue(Files.isDirectory(PLANTILLAS),
                "No se encontró el directorio de plantillas");

        List<String> infracciones = new ArrayList<>();

        try (Stream<Path> archivos = Files.walk(PLANTILLAS)) {

            List<Path> plantillas = archivos
                    .filter(Files::isRegularFile)
                    .filter(archivo -> archivo.toString().endsWith(".html"))
                    .toList();

            assertFalse(plantillas.isEmpty(),
                    "No se encontraron plantillas HTML para verificar");

            for (Path plantilla : plantillas) {

                String contenido = Files.readString(plantilla);

                if (ATRIBUTO_STYLE.matcher(contenido).find()) {
                    infracciones.add(plantilla + ": atributo style");
                }

                if (ETIQUETA_STYLE.matcher(contenido).find()) {
                    infracciones.add(plantilla + ": etiqueta <style>");
                }

                if (SCRIPT_INLINE.matcher(contenido).find()) {
                    infracciones.add(plantilla + ": script en línea");
                }
            }
        }

        assertTrue(infracciones.isEmpty(),
                () -> "Se encontró código en línea:\n"
                        + String.join("\n", infracciones));
    }
}
