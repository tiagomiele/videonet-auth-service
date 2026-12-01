package br.com.videonet.auth.usecase.usuario;

public class LinkConfirmacaoInvalidoException extends RuntimeException {

  public LinkConfirmacaoInvalidoException() {
    super("link de confirmação inválido ou expirado");
  }
}
