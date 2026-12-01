package br.com.videonet.auth.usecase.usuario;

public class EmailNaoConfirmadoException extends RuntimeException {

  public EmailNaoConfirmadoException() {
    super("confirme o e-mail pelo link enviado no cadastro antes de entrar");
  }
}
