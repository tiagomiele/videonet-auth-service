package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.RegraDeNegocioException;
import br.com.videonet.auth.domain.usuario.Usuario;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

public class AutenticarUsuario {

  private final UsuarioRepositorio repositorio;
  private final CodificadorSenha codificador;
  private final EmissorToken emissor;
  private final LimitadorTentativas limitador;
  // Comparado quando o e-mail não existe, para o tempo de resposta não revelar cadastros.
  private final String hashFicticio;

  public AutenticarUsuario(
      UsuarioRepositorio repositorio,
      CodificadorSenha codificador,
      EmissorToken emissor,
      LimitadorTentativas limitador) {
    this.repositorio = repositorio;
    this.codificador = codificador;
    this.emissor = emissor;
    this.limitador = limitador;
    this.hashFicticio = codificador.codificar("videonet-hash-ficticio");
  }

  /**
   * @param origem endereço de quem tenta entrar (IP), para o limite de tentativas
   */
  public EmissorToken.TokenEmitido executar(String email, String senha, String origem) {
    String chave = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    limitador
        .tempoBloqueado(chave, origem)
        .ifPresent(
            espera -> {
              throw new TentativasExcedidasException(espera);
            });

    Optional<Usuario> usuario = buscar(email);
    String hash = usuario.map(Usuario::senhaHash).orElse(hashFicticio);
    // O BCrypt ignora o que passa de 72 bytes; uma senha maior nunca foi cadastrada.
    boolean senhaConfere =
        senha != null
            && codificador.confere(senha, hash)
            && senha.getBytes(StandardCharsets.UTF_8).length <= CadastrarUsuario.SENHA_MAXIMA_BYTES;
    if (usuario.isEmpty() || !senhaConfere) {
      limitador.registrarFalha(chave, origem);
      throw new CredenciaisInvalidasException();
    }
    if (!usuario.get().emailConfirmado()) {
      throw new EmailNaoConfirmadoException();
    }
    limitador.limpar(chave);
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
