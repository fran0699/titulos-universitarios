package pa.edu.utp.titulos_universitarios;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.HexFormat;

import pa.edu.utp.titulos_universitarios.entity.Graduado;

/** T-2.8.1 (HU-2.8): huella SHA-256 de los cinco datos de emisión de un título. */
public final class HuellaIntegridad {

    private HuellaIntegridad() {
    }

    /** Huella del título con sus datos actuales; null si falta algún dato de emisión. */
    public static String calcular(Titulo titulo) {
        if (titulo == null) {
            return null;
        }
        LocalDate fecha = titulo.getFechaRevision() == null
                ? null : titulo.getFechaRevision().toLocalDate();
        return calcular(titulo.getIdentificador(), titulo.getGraduado(),
                titulo.getNombreGraduado(), titulo.getNombreTitulo(), fecha);
    }

    public static String calcular(String identificador, Graduado graduado,
            String nombreGraduado, String nombreTitulo, LocalDate fechaEmision) {
        if (graduado == null || graduado.getTipoDocumento() == null
                || vacio(identificador) || vacio(graduado.getNumeroDocumento())
                || vacio(nombreGraduado) || vacio(nombreTitulo) || fechaEmision == null) {
            return null;
        }
        String texto = "identificador=" + identificador
                + "\ntipoDocumento=" + graduado.getTipoDocumento().name()
                + "\nnumeroDocumento=" + graduado.getNumeroDocumento()
                + "\ngraduado=" + nombreGraduado
                + "\ntitulo=" + nombreTitulo
                + "\nfechaEmision=" + fechaEmision;
        String nfc = Normalizer.normalize(texto, Normalizer.Form.NFC);
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(nfc.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 8 grupos de 8 caracteres separados por un espacio (credencial y verificación). */
    public static String formatear(String huella) {
        if (huella == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < huella.length(); i += 8) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(huella, i, Math.min(i + 8, huella.length()));
        }
        return sb.toString();
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }
}
