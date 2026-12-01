package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.Usuario;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Repositório em memória e codificador reversível para testar os casos de uso. */
public final class FakeUsuarios implements UsuarioRepositorio, CodificadorSenha {

  private final Map<UUID, Usuario> dados = new HashMap<>();
  int comparacoes;

  @Override
  public boolean existePorEmail(Email email) {
    return buscarPorEmail(email).isPresent();
  }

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
  public String codificar(String senha) {
    return "hash:" + senha;
  }

  @Override
  public boolean confere(String senha, String hash) {
    comparacoes++;
    return hash.equals(codificar(senha));
  }
}
