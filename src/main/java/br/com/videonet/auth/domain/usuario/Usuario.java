package br.com.videonet.auth.domain.usuario;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Usuário do VideoNet. Guarda apenas o hash da senha, nunca a senha em texto. Só entra no sistema
 * depois de confirmar o e-mail ({@code emailConfirmadoEm} preenchido).
 */
public record Usuario(
    UUID id,
    String nome,
    Email email,
    String senhaHash,
    Instant criadoEm,
    Instant emailConfirmadoEm) {

  private static final int NOME_MINIMO = 2;
  private static final int NOME_MAXIMO = 120;

  public Usuario {
    Objects.requireNonNull(id, "id é obrigatório");
    Objects.requireNonNull(email, "email é obrigatório");
    Objects.requireNonNull(criadoEm, "criadoEm é obrigatório");
    if (nome == null || nome.isBlank()) {
      throw new RegraDeNegocioException("nome é obrigatório");
    }
    nome = nome.trim();
    if (nome.length() < NOME_MINIMO || nome.length() > NOME_MAXIMO) {
      throw new RegraDeNegocioException(
          "nome deve ter entre " + NOME_MINIMO + " e " + NOME_MAXIMO + " caracteres");
    }
    if (senhaHash == null || senhaHash.isBlank()) {
      throw new RegraDeNegocioException("hash da senha é obrigatório");
    }
  }

  public static Usuario novo(String nome, Email email, String senhaHash, Instant agora) {
    return new Usuario(UUID.randomUUID(), nome, email, senhaHash, agora, null);
  }

  public boolean emailConfirmado() {
    return emailConfirmadoEm != null;
  }

  public Usuario confirmarEmail(Instant agora) {
    return new Usuario(id, nome, email, senhaHash, criadoEm, agora);
  }

  @Override
  public String toString() {
    return "Usuario[id=" + id + ", email=" + email + "]";
  }
}
