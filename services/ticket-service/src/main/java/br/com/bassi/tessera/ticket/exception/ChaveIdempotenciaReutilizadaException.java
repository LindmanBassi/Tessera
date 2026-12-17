package br.com.bassi.tessera.ticket.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public class ChaveIdempotenciaReutilizadaException extends TesseraException {

    public ChaveIdempotenciaReutilizadaException() {
        super("Esta Idempotency-Key já foi usada em uma compra com dados diferentes");
    }

    @Override
    public ProblemDetail toProblemDetail() {
        var pd = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_CONTENT);

        pd.setTitle("Chave de idempotência reutilizada");
        pd.setDetail(getMessage());
        return pd;
    }
}
