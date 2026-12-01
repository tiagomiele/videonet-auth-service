package br.com.videonet.auth.usecase.notificacao;

public class FalhaEnvioEmailException extends RuntimeException {

  public FalhaEnvioEmailException(Throwable causa) {
    super("não foi possível enviar o e-mail", causa);
  }
}
