package br.com.bassi.tessera.ticket.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public abstract class TesseraException extends RuntimeException {

    protected TesseraException(String mensagem) {
        super(mensagem);
    }

    public ProblemDetail toProblemDetail() {
        var pd = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);

        pd.setTitle("Erro interno do Tessera");
        pd.setDetail("Entre em contato com o suporte");
        return pd;
    }
}
