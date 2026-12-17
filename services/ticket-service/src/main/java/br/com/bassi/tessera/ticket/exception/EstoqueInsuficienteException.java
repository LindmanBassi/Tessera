package br.com.bassi.tessera.ticket.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public class EstoqueInsuficienteException extends TesseraException {

    public EstoqueInsuficienteException() {
        super("Estoque insuficiente no lote");
    }

    @Override
    public ProblemDetail toProblemDetail() {
        var pd = ProblemDetail.forStatus(HttpStatus.CONFLICT);

        pd.setTitle("Estoque insuficiente");
        pd.setDetail(getMessage());
        return pd;
    }
}
