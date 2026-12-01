package br.com.videonet.auth.adapter.persistencia;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.Usuario;
import br.com.videonet.auth.usecase.usuario.EmailJaCadastradoException;
import br.com.videonet.auth.usecase.usuario.UsuarioRepositorio;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioRepositorioJpa implements UsuarioRepositorio {

  private final UsuarioJpaRepository jpa;

  public UsuarioRepositorioJpa(UsuarioJpaRepository jpa) {
    this.jpa = jpa;
  }

  @Override
  public boolean existePorEmail(Email email) {
    return jpa.existsByEmail(email.valor());
  }

  @Override
  public Optional<Usuario> buscarPorEmail(Email email) {
    return jpa.findByEmail(email.valor()).map(UsuarioEntity::paraDominio);
  }

  @Override
  public Optional<Usuario> buscarPorId(UUID id) {
    return jpa.findById(id).map(UsuarioEntity::paraDominio);
  }

  @Override
  public Usuario salvar(Usuario usuario) {
    try {
      return jpa.saveAndFlush(UsuarioEntity.de(usuario)).paraDominio();
    } catch (DataIntegrityViolationException e) {
      // Dois cadastros simultâneos com o mesmo e-mail: a constraint única decide.
      throw new EmailJaCadastradoException();
    }
  }
}
