package pa.edu.utp.titulos_universitarios;

public enum EstadoTitulo {
    PENDIENTE,
    APROBADO,
    RECHAZADO,
    // T-3.2.1 (HU-3.2): estados finales, no tienen vuelta atras.
    REVOCADO,
    SUSTITUIDO
}