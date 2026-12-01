package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.ConfirmacaoEmail;
import java.util.Optional;
import java.util.UUID;

public interface ConfirmacoesEmail {

  void salvar(ConfirmacaoEmail confirmacao);

  Optional<ConfirmacaoEmail> buscarPorTokenHash(String tokenHash);

  Optional<ConfirmacaoEmail> buscarPorUsuario(UUID usuarioId);

  void remover(UUID usuarioId);
}
