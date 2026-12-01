package br.com.videonet.auth.usecase.usuario;

/**
 * Mensagem única para e-mail inexistente e senha errada, para não revelar quais e-mails existem.
 */
public class CredenciaisInvalidasException extends RuntimeException {

  public CredenciaisInvalidasException() {
    super("e-mail ou senha inválidos");
  }
}
