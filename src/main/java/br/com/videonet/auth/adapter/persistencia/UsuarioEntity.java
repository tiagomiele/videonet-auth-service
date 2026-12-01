package br.com.videonet.auth.adapter.persistencia;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.Usuario;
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
@Table(name = "usuarios")
public class UsuarioEntity implements Persistable<UUID> {

  @Id private UUID id;

  @Column(nullable = false, length = 120)
  private String nome;

  @Column(nullable = false, length = 254, unique = true)
  private String email;

  @Column(name = "senha_hash", nullable = false, length = 100)
  private String senhaHash;

  @Column(name = "criado_em", nullable = false)
  private Instant criadoEm;

  @Column(name = "email_confirmado_em")
  private Instant emailConfirmadoEm;

  // O id é gerado no domínio; sem esta marca o Spring Data faria merge (SELECT + INSERT).
  @Transient private boolean novo = true;

  protected UsuarioEntity() {}

  static UsuarioEntity de(Usuario usuario) {
    UsuarioEntity entidade = new UsuarioEntity();
    entidade.id = usuario.id();
    entidade.nome = usuario.nome();
    entidade.email = usuario.email().valor();
    entidade.senhaHash = usuario.senhaHash();
    entidade.criadoEm = usuario.criadoEm();
    entidade.emailConfirmadoEm = usuario.emailConfirmadoEm();
    return entidade;
  }

  Usuario paraDominio() {
    return new Usuario(id, nome, new Email(email), senhaHash, criadoEm, emailConfirmadoEm);
  }

  @Override
  public UUID getId() {
    return id;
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
