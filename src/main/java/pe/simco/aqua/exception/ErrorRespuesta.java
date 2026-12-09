package pe.simco.aqua.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorRespuesta(String codigo, String mensaje, String campo) {
    public static ErrorRespuesta de(CodigoError codigo, String mensaje, String campo) {
        return new ErrorRespuesta(codigo.name(), mensaje, campo);
    }
}
