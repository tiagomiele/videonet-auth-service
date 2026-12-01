package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.Usuario;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepositorio {

  Optional<Usuario> buscarPorEmail(Email email);

  Optional<Usuario> buscarPorId(UUID id);

  /**
   * Grava um usuário novo.
   *
   * @throws EmailJaCadastradoException se outro cadastro com o mesmo e-mail chegou antes
   */
  Usuario salvar(Usuario usuario);

  void marcarEmailConfirmado(UUID id, Instant confirmadoEm);

  /** Remove o usuário e a confirmação pendente dele. */
  void remover(UUID id);
}
