package pa.edu.utp.titulos_universitarios;

public class TituloValidationException extends IllegalArgumentException {

    private final String campo;
    private final Long tituloId;

    public TituloValidationException(String campo, String mensaje) {
        this(campo, mensaje, null);
    }

    public TituloValidationException(
            String campo, String mensaje, Long tituloId) {
        super(mensaje);
        this.campo = campo;
        this.tituloId = tituloId;
    }

    public String getCampo() {
        return campo;
    }

    public Long getTituloId() {
        return tituloId;
    }
}