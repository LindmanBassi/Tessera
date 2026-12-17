package br.com.bassi.tessera.ticket.handler;

import br.com.bassi.tessera.ticket.dto.CampoInvalidoResponse;
import br.com.bassi.tessera.ticket.exception.TesseraException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(TesseraException.class)
    public ProblemDetail handleTesseraException(TesseraException e) {

        return e.toProblemDetail();
    }

    @ExceptionHandler(BindException.class)
    public ProblemDetail handleBindException(BindException e) {

        var camposInvalidos = e.getFieldErrors()
                .stream()
                .map(fe -> new CampoInvalidoResponse(fe.getField(), fe.isBindingFailure() ? "Valor inválido" : fe.getDefaultMessage()))
                .toList();

        var pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        pd.setTitle("Parâmetros inválidos");
        pd.setDetail("Existem campos inválidos na requisição");
        pd.setProperty("campos-invalidos", camposInvalidos);
        return pd;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e) {

        var pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        pd.setTitle("Parâmetros inválidos");
        pd.setDetail("Valor inválido para o parâmetro '" + e.getName() + "'");
        return pd;
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail handleMissingRequestHeaderException(MissingRequestHeaderException e) {

        var pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        pd.setTitle("Requisição inválida");
        pd.setDetail("Header obrigatório ausente: " + e.getHeaderName());
        return pd;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {

        var pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        pd.setTitle("Requisição inválida");
        pd.setDetail("Corpo da requisição ausente ou malformado");
        return pd;
    }
}
