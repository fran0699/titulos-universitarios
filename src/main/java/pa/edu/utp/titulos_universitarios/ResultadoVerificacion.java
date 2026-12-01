package pa.edu.utp.titulos_universitarios;

/**
 * T-3.1.2 (HU-3.1): los unicos datos que la verificacion publica muestra de un
 * titulo. La plantilla recibe este objeto y no la entidad Titulo, asi el
 * documento completo, quien aprobo y el id interno no pueden llegar a la pagina.
 *
 * Las fechas para las personas ya vienen como texto en espanol e ingles.
 *
 * T-3.5.1 (HU-3.5): las dos ultimas fechas van en formato ISO para la API que
 * leen otros sistemas: la emision como AAAA-MM-DD y la consulta como ISO 8601
 * con la hora de Panama (por ejemplo 2026-11-29T14:03:12-05:00).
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
        String fechaConsultaIso) {
}