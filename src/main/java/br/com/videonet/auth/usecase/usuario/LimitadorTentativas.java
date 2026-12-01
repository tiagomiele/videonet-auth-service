package br.com.videonet.auth.usecase.usuario;

import java.time.Duration;
import java.util.Optional;

/** Conta as falhas de login por e-mail e por origem (IP) dentro de uma janela de tempo. */
public interface LimitadorTentativas {

  /**
   * @return quanto falta para liberar, quando o e-mail ou a origem passaram do limite
   */
  Optional<Duration> tempoBloqueado(String email, String origem);

  void registrarFalha(String email, String origem);

  void limpar(String email);
}
