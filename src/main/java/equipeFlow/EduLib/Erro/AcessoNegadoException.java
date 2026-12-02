package equipeFlow.EduLib.Erro;

import org.springframework.http.HttpStatus;

/** 403: credencial válida, mas sem permissão sobre o recurso. */
public class AcessoNegadoException extends ApiException {
    public AcessoNegadoException() {
        super(HttpStatus.FORBIDDEN, "ACESSO_NEGADO", "Você não possui permissão sobre este recurso.");
    }
}
