package br.com.videonet.auth.usecase.usuario;

public class EmailJaCadastradoException extends RuntimeException {

  public EmailJaCadastradoException() {
    super("e-mail já cadastrado");
  }
}
