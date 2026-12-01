package br.com.videonet.auth.adapter.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "mensagens_processadas")
public class MensagemProcessadaEntity implements Persistable<String> {

  @Id
  @Column(name = "message_id", length = 100)
  private String messageId;

  @Column(name = "processada_em", nullable = false)
  private Instant processadaEm;

  @Transient private boolean novo = true;

  protected MensagemProcessadaEntity() {}

  MensagemProcessadaEntity(String messageId, Instant processadaEm) {
    this.messageId = messageId;
    this.processadaEm = processadaEm;
  }

  @Override
  public String getId() {
    return messageId;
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
