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

  /** Devolve {@code false} se o usuário não existe mais. */
  boolean marcarEmailConfirmado(UUID id, Instant confirmadoEm);

  /**
   * Remove o usuário e a confirmação pendente dele, só se o e-mail ainda não foi confirmado. A
   * condição fica no próprio comando para uma confirmação concorrente nunca perder a conta.
   *
   * @return {@code false} se o usuário não existe ou já foi confirmado
   */
  boolean removerPendente(UUID id);
}
