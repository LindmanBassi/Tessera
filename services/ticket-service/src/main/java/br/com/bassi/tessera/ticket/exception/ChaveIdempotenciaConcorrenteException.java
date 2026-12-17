package br.com.bassi.tessera.ticket.exception;

public class ChaveIdempotenciaConcorrenteException extends RuntimeException {

    public ChaveIdempotenciaConcorrenteException(Throwable causa) {
        super("Chave de idempotência gravada por outra requisição", causa);
    }
}
