package br.com.videonet.auth.adapter.web;

import br.com.videonet.auth.domain.usuario.RegraDeNegocioException;
import br.com.videonet.auth.usecase.notificacao.FalhaEnvioEmailException;
import br.com.videonet.auth.usecase.usuario.CredenciaisInvalidasException;
import br.com.videonet.auth.usecase.usuario.EmailJaCadastradoException;
import br.com.videonet.auth.usecase.usuario.EmailNaoConfirmadoException;
import br.com.videonet.auth.usecase.usuario.LinkConfirmacaoInvalidoException;
import br.com.videonet.auth.usecase.usuario.TentativasExcedidasException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Converte as exceções dos casos de uso em respostas RFC 7807 ({@link ProblemDetail}). */
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);

  @ExceptionHandler(RegraDeNegocioException.class)
  ProblemDetail dadosInvalidos(RegraDeNegocioException e) {
    return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", e.getMessage());
  }

  @ExceptionHandler(LinkConfirmacaoInvalidoException.class)
  ProblemDetail linkInvalido(LinkConfirmacaoInvalidoException e) {
    return problema(HttpStatus.BAD_REQUEST, "Link inválido", e.getMessage());
  }

  @ExceptionHandler(EmailJaCadastradoException.class)
  ProblemDetail emailJaCadastrado(EmailJaCadastradoException e) {
    return problema(HttpStatus.CONFLICT, "E-mail já cadastrado", e.getMessage());
  }

  @ExceptionHandler(CredenciaisInvalidasException.class)
  ProblemDetail credenciaisInvalidas(CredenciaisInvalidasException e) {
    return problema(HttpStatus.UNAUTHORIZED, "Não autorizado", e.getMessage());
  }

  @ExceptionHandler(EmailNaoConfirmadoException.class)
  ProblemDetail emailNaoConfirmado(EmailNaoConfirmadoException e) {
    return problema(HttpStatus.FORBIDDEN, "E-mail não confirmado", e.getMessage());
  }

  @ExceptionHandler(TentativasExcedidasException.class)
  ResponseEntity<ProblemDetail> tentativasExcedidas(TentativasExcedidasException e) {
    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
        .header(HttpHeaders.RETRY_AFTER, String.valueOf(e.espera().toSeconds()))
        .body(problema(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas", e.getMessage()));
  }

  @ExceptionHandler(FalhaEnvioEmailException.class)
  ProblemDetail emailIndisponivel(FalhaEnvioEmailException e) {
    LOG.error("Falha ao enviar o e-mail de confirmação", e);
    return problema(
        HttpStatus.SERVICE_UNAVAILABLE,
        "E-mail indisponível",
        "não foi possível enviar o e-mail de confirmação; tente o cadastro novamente");
  }

  private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
    ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
    problema.setTitle(titulo);
    return problema;
  }
}
