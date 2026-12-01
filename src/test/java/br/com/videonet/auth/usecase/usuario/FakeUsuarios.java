package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.ConfirmacaoEmail;
import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.Usuario;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Implementações em memória das portas, para testar os casos de uso. */
public class FakeUsuarios implements UsuarioRepositorio, CodificadorSenha, LimitadorTentativas {

  private final Map<UUID, Usuario> dados = new HashMap<>();
  final Map<UUID, ConfirmacaoEmail> confirmacoes = new HashMap<>();
  final Map<String, Integer> falhas = new HashMap<>();
  int comparacoes;
  int limiteFalhas = Integer.MAX_VALUE;

  @Override
  public Optional<Usuario> buscarPorEmail(Email email) {
    return dados.values().stream().filter(u -> u.email().equals(email)).findFirst();
  }

  @Override
  public Optional<Usuario> buscarPorId(UUID id) {
    return Optional.ofNullable(dados.get(id));
  }

  @Override
  public Usuario salvar(Usuario usuario) {
    dados.put(usuario.id(), usuario);
    return usuario;
  }

  @Override
  public boolean marcarEmailConfirmado(UUID id, Instant confirmadoEm) {
    return dados.computeIfPresent(id, (k, u) -> u.confirmarEmail(confirmadoEm)) != null;
  }

  @Override
  public boolean removerPendente(UUID id) {
    Usuario usuario = dados.get(id);
    if (usuario == null || usuario.emailConfirmado()) {
      return false;
    }
    dados.remove(id);
    confirmacoes.remove(id);
    return true;
  }

  @Override
  public String codificar(String senha) {
    return "hash:" + senha;
  }

  @Override
  public boolean confere(String senha, String hash) {
    comparacoes++;
    return hash.equals(codificar(senha));
  }

  // Classe separada: remover(UUID) existe nas duas portas com significados diferentes.
  final ConfirmacoesEmail confirmacoesEmail =
      new ConfirmacoesEmail() {
        @Override
        public void salvar(ConfirmacaoEmail confirmacao) {
          confirmacoes.put(confirmacao.usuarioId(), confirmacao);
        }

        @Override
        public Optional<ConfirmacaoEmail> buscarPorTokenHash(String tokenHash) {
          return confirmacoes.values().stream()
              .filter(c -> c.tokenHash().equals(tokenHash))
              .findFirst();
        }

        @Override
        public Optional<ConfirmacaoEmail> buscarPorUsuario(UUID usuarioId) {
          return Optional.ofNullable(confirmacoes.get(usuarioId));
        }

        @Override
        public void remover(UUID usuarioId) {
          confirmacoes.remove(usuarioId);
        }
      };

  @Override
  public Optional<Duration> tempoBloqueado(String email, String origem) {
    return falhas.getOrDefault(email, 0) >= limiteFalhas
        ? Optional.of(Duration.ofMinutes(15))
        : Optional.empty();
  }

  @Override
  public void registrarFalha(String email, String origem) {
    falhas.merge(email, 1, Integer::sum);
  }

  @Override
  public void limpar(String email) {
    falhas.remove(email);
  }
}
