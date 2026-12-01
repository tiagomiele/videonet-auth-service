package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.RegraDeNegocioException;
import br.com.videonet.auth.domain.usuario.Usuario;
import java.util.Optional;

public class AutenticarUsuario {

  private final UsuarioRepositorio repositorio;
  private final CodificadorSenha codificador;
  private final EmissorToken emissor;
  // Comparado quando o e-mail não existe, para o tempo de resposta não revelar cadastros.
  private final String hashFicticio;

  public AutenticarUsuario(
      UsuarioRepositorio repositorio, CodificadorSenha codificador, EmissorToken emissor) {
    this.repositorio = repositorio;
    this.codificador = codificador;
    this.emissor = emissor;
    this.hashFicticio = codificador.codificar("videonet-hash-ficticio");
  }

  public EmissorToken.TokenEmitido executar(String email, String senha) {
    Optional<Usuario> usuario = buscar(email);
    String hash = usuario.map(Usuario::senhaHash).orElse(hashFicticio);
    boolean senhaConfere = senha != null && codificador.confere(senha, hash);
    if (usuario.isEmpty() || !senhaConfere) {
      throw new CredenciaisInvalidasException();
    }
    return emissor.emitir(usuario.get());
  }

  private Optional<Usuario> buscar(String email) {
    try {
      return repositorio.buscarPorEmail(new Email(email));
    } catch (RegraDeNegocioException e) {
      return Optional.empty();
    }
  }
}
