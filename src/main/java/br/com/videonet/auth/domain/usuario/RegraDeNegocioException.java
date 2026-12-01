package br.com.videonet.auth.domain.usuario;

/** Violação de uma regra do domínio (dado inválido). */
public class RegraDeNegocioException extends RuntimeException {

  public RegraDeNegocioException(String mensagem) {
    super(mensagem);
  }
}
