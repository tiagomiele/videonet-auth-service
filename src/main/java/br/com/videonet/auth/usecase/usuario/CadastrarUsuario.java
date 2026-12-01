package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.RegraDeNegocioException;
import br.com.videonet.auth.domain.usuario.Usuario;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

public class CadastrarUsuario {

  static final int SENHA_MINIMA = 8;
  // Limite do BCrypt: bytes além de 72 são ignorados.
  static final int SENHA_MAXIMA_BYTES = 72;

  private final UsuarioRepositorio repositorio;
  private final CodificadorSenha codificador;
  private final Clock relogio;

  public CadastrarUsuario(
      UsuarioRepositorio repositorio, CodificadorSenha codificador, Clock relogio) {
    this.repositorio = repositorio;
    this.codificador = codificador;
    this.relogio = relogio;
  }

  public Usuario executar(Comando comando) {
    Email email = new Email(comando.email());
    validarSenha(comando.senha());
    if (repositorio.existePorEmail(email)) {
      throw new EmailJaCadastradoException();
    }
    Usuario usuario =
        Usuario.novo(
            comando.nome(), email, codificador.codificar(comando.senha()), relogio.instant());
    return repositorio.salvar(usuario);
  }

  private static void validarSenha(String senha) {
    if (senha == null || senha.length() < SENHA_MINIMA) {
      throw new RegraDeNegocioException(
          "senha deve ter pelo menos " + SENHA_MINIMA + " caracteres");
    }
    if (senha.getBytes(StandardCharsets.UTF_8).length > SENHA_MAXIMA_BYTES) {
      throw new RegraDeNegocioException(
          "senha deve ter no máximo " + SENHA_MAXIMA_BYTES + " bytes");
    }
  }

  public record Comando(String nome, String email, String senha) {
    @Override
    public String toString() {
      return "Comando[nome=" + nome + ", email=" + email + "]";
    }
  }
}
