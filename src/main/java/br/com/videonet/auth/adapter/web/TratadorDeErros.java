package br.com.videonet.auth.adapter.web;

import br.com.videonet.auth.domain.usuario.RegraDeNegocioException;
import br.com.videonet.auth.usecase.usuario.CredenciaisInvalidasException;
import br.com.videonet.auth.usecase.usuario.EmailJaCadastradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Converte as exceções dos casos de uso em respostas RFC 7807 ({@link ProblemDetail}). */
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

  @ExceptionHandler(RegraDeNegocioException.class)
  ProblemDetail dadosInvalidos(RegraDeNegocioException e) {
    return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", e.getMessage());
  }

  @ExceptionHandler(EmailJaCadastradoException.class)
  ProblemDetail emailJaCadastrado(EmailJaCadastradoException e) {
    return problema(HttpStatus.CONFLICT, "E-mail já cadastrado", e.getMessage());
  }

  @ExceptionHandler(CredenciaisInvalidasException.class)
  ProblemDetail credenciaisInvalidas(CredenciaisInvalidasException e) {
    return problema(HttpStatus.UNAUTHORIZED, "Não autorizado", e.getMessage());
  }

  private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
    ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
    problema.setTitle(titulo);
    return problema;
  }
}
