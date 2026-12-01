package br.com.videonet.auth.domain.usuario;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Link de confirmação pendente. Guarda só o hash do token enviado por e-mail. */
public record ConfirmacaoEmail(UUID usuarioId, String tokenHash, Instant expiraEm) {

  public ConfirmacaoEmail {
    Objects.requireNonNull(usuarioId, "usuarioId é obrigatório");
    Objects.requireNonNull(tokenHash, "tokenHash é obrigatório");
    Objects.requireNonNull(expiraEm, "expiraEm é obrigatório");
  }

  public boolean expirada(Instant agora) {
    return !agora.isBefore(expiraEm);
  }
}
