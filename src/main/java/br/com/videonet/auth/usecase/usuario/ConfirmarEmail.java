package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.ConfirmacaoEmail;
import java.time.Clock;
import java.time.Instant;

public class ConfirmarEmail {

  private final UsuarioRepositorio repositorio;
  private final ConfirmacoesEmail confirmacoes;
  private final Clock relogio;

  public ConfirmarEmail(
      UsuarioRepositorio repositorio, ConfirmacoesEmail confirmacoes, Clock relogio) {
    this.repositorio = repositorio;
    this.confirmacoes = confirmacoes;
    this.relogio = relogio;
  }

  public void executar(String token) {
    if (token == null || token.isBlank()) {
      throw new LinkConfirmacaoInvalidoException();
    }
    Instant agora = relogio.instant();
    ConfirmacaoEmail confirmacao =
        confirmacoes
            .buscarPorTokenHash(TokenConfirmacao.hash(token))
            .filter(c -> !c.expirada(agora))
            .orElseThrow(LinkConfirmacaoInvalidoException::new);
    if (!repositorio.marcarEmailConfirmado(confirmacao.usuarioId(), agora)) {
      throw new LinkConfirmacaoInvalidoException();
    }
    confirmacoes.remover(confirmacao.usuarioId());
  }
}
