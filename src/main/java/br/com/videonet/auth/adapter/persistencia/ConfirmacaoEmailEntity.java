package br.com.videonet.auth.adapter.persistencia;

import br.com.videonet.auth.domain.usuario.ConfirmacaoEmail;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "confirmacoes_email")
public class ConfirmacaoEmailEntity implements Persistable<UUID> {

  @Id
  @Column(name = "usuario_id")
  private UUID usuarioId;

  @Column(name = "token_hash", nullable = false, length = 64, unique = true)
  private String tokenHash;

  @Column(name = "expira_em", nullable = false)
  private Instant expiraEm;

  @Transient private boolean novo = true;

  protected ConfirmacaoEmailEntity() {}

  static ConfirmacaoEmailEntity de(ConfirmacaoEmail confirmacao) {
    ConfirmacaoEmailEntity entidade = new ConfirmacaoEmailEntity();
    entidade.usuarioId = confirmacao.usuarioId();
    entidade.tokenHash = confirmacao.tokenHash();
    entidade.expiraEm = confirmacao.expiraEm();
    return entidade;
  }

  ConfirmacaoEmail paraDominio() {
    return new ConfirmacaoEmail(usuarioId, tokenHash, expiraEm);
  }

  @Override
  public UUID getId() {
    return usuarioId;
  }

  @Override
  public boolean isNew() {
    return novo;
  }

  @PostLoad
  @PostPersist
  void marcarComoExistente() {
    novo = false;
  }
}
