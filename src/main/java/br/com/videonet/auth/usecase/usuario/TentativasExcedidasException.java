package br.com.videonet.auth.usecase.usuario;

import java.time.Duration;

public class TentativasExcedidasException extends RuntimeException {

  private final transient Duration espera;

  public TentativasExcedidasException(Duration espera) {
    super("muitas tentativas de login; tente novamente mais tarde");
    this.espera = espera;
  }

  public Duration espera() {
    return espera;
  }
}
