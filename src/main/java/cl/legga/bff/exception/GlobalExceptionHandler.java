
package cl.legga.bff.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientResponseException;

import java.time.OffsetDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public record ErrorResponse(
            OffsetDateTime timestamp,
            int status,
            String error,
            String mensaje) {
    }

    /**
     * Maneja errores HTTP recibidos desde los microservicios.
     */
    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<ErrorResponse> manejarErrorMicroservicio(
            RestClientResponseException ex) {

        int codigoOriginal = ex.getStatusCode().value();

        HttpStatus status = HttpStatus.resolve(codigoOriginal);

        if (status == null || status.is5xxServerError()) {
            status = HttpStatus.BAD_GATEWAY;
        }

        log.warn(
                "Error HTTP recibido desde microservicio. Código original: {}",
                codigoOriginal);

        ErrorResponse error = new ErrorResponse(
                OffsetDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                status == HttpStatus.NOT_FOUND
                        ? "El recurso solicitado no existe."
                        : "No fue posible completar la solicitud al microservicio.");

        return ResponseEntity.status(status).body(error);
    }
}
