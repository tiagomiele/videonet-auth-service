package br.com.videonet.auth.adapter.persistencia;

import br.com.videonet.auth.usecase.notificacao.RegistroMensagensProcessadas;
import java.time.Clock;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class RegistroMensagensProcessadasJpa implements RegistroMensagensProcessadas {

  private final MensagemProcessadaJpaRepository jpa;
  private final Clock relogio;

  public RegistroMensagensProcessadasJpa(MensagemProcessadaJpaRepository jpa, Clock relogio) {
    this.jpa = jpa;
    this.relogio = relogio;
  }

  @Override
  public boolean jaProcessada(String messageId) {
    return jpa.existsById(messageId);
  }

  @Override
  public void registrar(String messageId) {
    try {
      jpa.saveAndFlush(new MensagemProcessadaEntity(messageId, relogio.instant()));
    } catch (DataIntegrityViolationException e) {
      // Outra réplica registrou a mesma mensagem ao mesmo tempo: nada a fazer.
    }
  }
}
