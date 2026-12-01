package br.com.videonet.auth.adapter.persistencia;

import br.com.videonet.auth.domain.usuario.ConfirmacaoEmail;
import br.com.videonet.auth.usecase.usuario.ConfirmacoesEmail;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ConfirmacoesEmailJpa implements ConfirmacoesEmail {

  private final ConfirmacaoEmailJpaRepository jpa;

  public ConfirmacoesEmailJpa(ConfirmacaoEmailJpaRepository jpa) {
    this.jpa = jpa;
  }

  @Override
  public void salvar(ConfirmacaoEmail confirmacao) {
    jpa.saveAndFlush(ConfirmacaoEmailEntity.de(confirmacao));
  }

  @Override
  public Optional<ConfirmacaoEmail> buscarPorTokenHash(String tokenHash) {
    return jpa.findByTokenHash(tokenHash).map(ConfirmacaoEmailEntity::paraDominio);
  }

  @Override
  public Optional<ConfirmacaoEmail> buscarPorUsuario(UUID usuarioId) {
    return jpa.findById(usuarioId).map(ConfirmacaoEmailEntity::paraDominio);
  }

  @Override
  @Transactional
  public void remover(UUID usuarioId) {
    jpa.remover(usuarioId);
  }
}
