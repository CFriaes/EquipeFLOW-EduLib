package equipeFlow.EduLib.Erro;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Erros de roteamento podem ocorrer antes de selecionar um controller. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class RoutingExceptionHandler {

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroPadronizadoDTO> tratarRotaInexistente(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErroPadronizadoDTO.de("ROTA_NAO_ENCONTRADA", "A rota solicitada não existe."));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroPadronizadoDTO> tratarMetodoNaoPermitido(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .headers(ex.getHeaders())
                .body(ErroPadronizadoDTO.de("METODO_NAO_PERMITIDO",
                        "O verbo HTTP '" + ex.getMethod() + "' não é permitido nesta rota."));
    }
}
