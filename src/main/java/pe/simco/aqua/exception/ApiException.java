package pe.simco.aqua.exception;

public class ApiException extends RuntimeException {
    private final CodigoError codigo;
    private final String campo;

    public ApiException(CodigoError codigo, String mensaje) { this(codigo, mensaje, null); }

    public ApiException(CodigoError codigo, String mensaje, String campo) {
        super(mensaje);
        this.codigo = codigo;
        this.campo = campo;
    }

    public CodigoError codigo() { return codigo; }

    public String campo() { return campo; }

    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(CodigoError.NO_ENCONTRADO, mensaje);
    }
}
