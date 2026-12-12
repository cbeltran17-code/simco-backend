package pe.simco.aqua.exception;

import static pe.simco.aqua.exception.CodigoError.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorRespuesta> negocio(ApiException e) {
        return responder(e.codigo(), e.getMessage(), e.campo());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorRespuesta> validacion(MethodArgumentNotValidException e) {
        var error = e.getBindingResult().getFieldErrors().stream().findFirst().orElse(null);
        return error == null ? responder(VALIDACION, "Datos inválidos.", null)
                : responder(VALIDACION, error.getDefaultMessage(), error.getField());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ErrorRespuesta> formato(Exception e) {
        return responder(VALIDACION, "La solicitud tiene un formato inválido.", null);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<ErrorRespuesta> parteFaltante(MissingServletRequestPartException e) {
        return "recibo".equals(e.getRequestPartName())
                ? responder(RECIBO_REQUERIDO, "Adjunta el recibo de pago.", "recibo")
                : responder(VALIDACION, "Faltan los datos de la solicitud.", e.getRequestPartName());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErrorRespuesta> muyGrande(MaxUploadSizeExceededException e) {
        return responder(RECIBO_TAMANO_EXCEDIDO,
                "El archivo supera el máximo de 5 MB. Reduce su tamaño e inténtalo de nuevo.", "recibo");
    }

    @ExceptionHandler(MultipartException.class)
    ResponseEntity<ErrorRespuesta> multipart(MultipartException e) {
        return responder(VALIDACION, "La solicitud tiene un formato inválido.", null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErrorRespuesta> sinRecurso(NoResourceFoundException e) {
        return responder(NO_ENCONTRADO, "Recurso no encontrado.", null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErrorRespuesta> metodo(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(405).body(ErrorRespuesta.de(VALIDACION, "Método no permitido.", null));
    }

    /** Las restricciones de unicidad son la última defensa ante peticiones simultáneas. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> integridad(DataIntegrityViolationException e) {
        String detalle = String.valueOf(e.getMostSpecificCause().getMessage());
        if (detalle.contains("uq_participante_dni")) {
            return responder(DNI_DUPLICADO, "Ya existe una inscripción con ese DNI en este evento.", "dni");
        }
        if (detalle.contains("uq_asignacion_participante_activa")) {
            return responder(GPS_PARTICIPANTE_YA_ASIGNADO,
                    "Este participante ya tiene un dispositivo GPS asignado.", "participanteId");
        }
        if (detalle.contains("uq_asignacion_dispositivo_activa")) {
            return responder(GPS_DISPOSITIVO_YA_ASIGNADO,
                    "Este dispositivo GPS ya está asignado a otro participante.", "dispositivoId");
        }
        return inesperado(e, null);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<?> inesperado(Exception e, HttpServletResponse respuesta) {
        // Un stream SSE (tiempo real) ya no admite un JSON de error: si el cliente se cerró,
        // no hay nada que responder y el error no es del servidor.
        if (respuesta != null && respuesta.getContentType() != null && respuesta.getContentType().startsWith(MediaType.TEXT_EVENT_STREAM_VALUE)) {
            log.debug("Stream de tiempo real cerrado: {}", e.getClass().getSimpleName());
            return ResponseEntity.noContent().build();
        }
        // Sin el mensaje de la excepción: puede contener datos personales.
        log.error("Error interno: {} en {}", e.getClass().getName(),
                Arrays.stream(e.getStackTrace()).limit(12).toList());
        return responder(ERROR_INTERNO, "Ocurrió un error inesperado. Inténtalo de nuevo.", null);
    }

    private ResponseEntity<ErrorRespuesta> responder(CodigoError codigo, String mensaje, String campo) {
        return ResponseEntity.status(codigo.status()).body(ErrorRespuesta.de(codigo, mensaje, campo));
    }
}
