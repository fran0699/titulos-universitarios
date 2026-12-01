package pa.edu.utp.titulos_universitarios;

/**
 * T-3.1.2 (HU-3.1): los unicos datos que la verificacion publica muestra de un
 * titulo. La plantilla recibe este objeto y no la entidad Titulo, asi el
 * documento completo, quien aprobo y el id interno no pueden llegar a la pagina.
 *
 * Las fechas ya vienen como texto en espanol e ingles. La huella (HU-2.8) viene
 * ya en 8 grupos de 8 caracteres.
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
        String huella,
        boolean coincide) {

    /**
     * T-2.8.3 (HU-2.8, CA4): la huella recalculada no coincide con la guardada.
     * No lleva ningun dato del titulo: solo el codigo y la fecha de la consulta.
     */
    public static ResultadoVerificacion noCoincide(
            String codigo, String fechaConsultaEs, String fechaConsultaEn) {
        return new ResultadoVerificacion(
                null, null, null, null, null, null, null,
                codigo, fechaConsultaEs, fechaConsultaEn, null, false);
    }
}
