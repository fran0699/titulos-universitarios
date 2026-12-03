package pa.edu.utp.titulos_universitarios;

/**
 * T-3.1.2 (HU-3.1): los unicos datos que la verificacion publica muestra de un
 * titulo. La plantilla recibe este objeto y no la entidad Titulo, asi el
 * documento completo, quien aprobo y el id interno no pueden llegar a la pagina.
 *
 * Las fechas para las personas ya vienen como texto en espanol e ingles. La
 * huella (HU-2.8) viene ya en 8 grupos de 8 caracteres.
 *
 * T-3.5.1 (HU-3.5): las fechas ISO van para la API que leen otros sistemas: la
 * emision como AAAA-MM-DD y la consulta como ISO 8601 con la hora de Panama
 * (por ejemplo 2026-11-29T14:03:12-05:00).
 */
public record ResultadoVerificacion(
        String graduado,
        String tipoDocumento,
        String documentoEnmascarado,
        String titulo,
        String institucion,
        String fechaEmisionEs,
        String fechaEmisionEn,
        String codigo,
        String fechaConsultaEs,
        String fechaConsultaEn,
        String fechaEmisionIso,
        String fechaConsultaIso,
        String huella,
        boolean coincide,
        String estado,
        String fechaCambioEs,
        String fechaCambioEn,
        String fechaCambioIso) {

    public static final String VALIDO = "VALIDO";
    public static final String REVOCADO = "REVOCADO";
    public static final String SUSTITUIDO = "SUSTITUIDO";

    /** T-3.2.3 (HU-3.2): el titulo fue revocado o sustituido (no es valido). */
    public boolean cambioDeEstado() {
        return REVOCADO.equals(estado) || SUSTITUIDO.equals(estado);
    }

    /**
     * T-3.2.3 (HU-3.2, CA5): titulo REVOCADO o SUSTITUIDO. Lleva los datos minimos
     * de un titulo valido y la fecha del cambio; nunca el motivo ni la huella.
     */
    public static ResultadoVerificacion conEstado(
            String estado,
            String graduado, String tipoDocumento, String documentoEnmascarado,
            String titulo, String institucion,
            String fechaEmisionEs, String fechaEmisionEn, String codigo,
            String fechaConsultaEs, String fechaConsultaEn,
            String fechaEmisionIso, String fechaConsultaIso,
            String fechaCambioEs, String fechaCambioEn, String fechaCambioIso) {
        return new ResultadoVerificacion(
                graduado, tipoDocumento, documentoEnmascarado, titulo, institucion,
                fechaEmisionEs, fechaEmisionEn, codigo,
                fechaConsultaEs, fechaConsultaEn,
                fechaEmisionIso, fechaConsultaIso,
                null, false,
                estado, fechaCambioEs, fechaCambioEn, fechaCambioIso);
    }

    /**
     * T-2.8.3 (HU-2.8, CA4): la huella recalculada no coincide con la guardada.
     * No lleva ningun dato del titulo: solo el codigo y la fecha de la consulta.
     */
    public static ResultadoVerificacion noCoincide(
            String codigo, String fechaConsultaEs, String fechaConsultaEn) {
        return new ResultadoVerificacion(
                null, null, null, null, null, null, null,
                codigo, fechaConsultaEs, fechaConsultaEn,
                null, null, null, false,
                VALIDO, null, null, null);
    }
}
