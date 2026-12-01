package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.ConfirmacaoEmail;
import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.RegraDeNegocioException;
import br.com.videonet.auth.domain.usuario.Usuario;
import br.com.videonet.auth.usecase.notificacao.EnviadorEmail;
import br.com.videonet.auth.usecase.notificacao.FalhaEnvioEmailException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Cria o usuário pendente e envia o link de confirmação do e-mail. */
public class CadastrarUsuario {

  static final int SENHA_MINIMA = 8;
  // Limite do BCrypt: bytes além de 72 são ignorados.
  static final int SENHA_MAXIMA_BYTES = 72;
  private static final DateTimeFormatter FORMATO_DATA =
      DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

  private final UsuarioRepositorio repositorio;
  private final ConfirmacoesEmail confirmacoes;
  private final CodificadorSenha codificador;
  private final EnviadorEmail enviador;
  private final Clock relogio;
  private final Configuracao configuracao;

  public CadastrarUsuario(
      UsuarioRepositorio repositorio,
      ConfirmacoesEmail confirmacoes,
      CodificadorSenha codificador,
      EnviadorEmail enviador,
      Clock relogio,
      Configuracao configuracao) {
    this.repositorio = repositorio;
    this.confirmacoes = confirmacoes;
    this.codificador = codificador;
    this.enviador = enviador;
    this.relogio = relogio;
    this.configuracao = configuracao;
  }

  public Usuario executar(Comando comando) {
    Email email = new Email(comando.email());
    validarSenha(comando.senha());
    Instant agora = relogio.instant();
    repositorio.buscarPorEmail(email).ifPresent(existente -> liberarSeVencido(existente, agora));

    Usuario usuario =
        repositorio.salvar(
            Usuario.novo(comando.nome(), email, codificador.codificar(comando.senha()), agora));
    String token = TokenConfirmacao.gerar();
    Instant expiraEm = agora.plus(configuracao.validade());
    confirmacoes.salvar(new ConfirmacaoEmail(usuario.id(), TokenConfirmacao.hash(token), expiraEm));
    try {
      enviador.enviar(
          email.valor(), "VideoNet: confirme seu e-mail", corpo(usuario, token, expiraEm));
    } catch (FalhaEnvioEmailException e) {
      // Sem o e-mail o cadastro nunca seria confirmado: desfaz para a pessoa tentar de novo.
      repositorio.removerPendente(usuario.id());
      throw e;
    }
    return usuario;
  }

  /**
   * Um cadastro pendente cujo link venceu não pode mais ser confirmado; liberá-lo impede que alguém
   * reserve para sempre o e-mail de outra pessoa.
   */
  private void liberarSeVencido(Usuario existente, Instant agora) {
    boolean pendenteValido =
        !existente.emailConfirmado()
            && confirmacoes
                .buscarPorUsuario(existente.id())
                .filter(c -> !c.expirada(agora))
                .isPresent();
    if (existente.emailConfirmado()
        || pendenteValido
        || !repositorio.removerPendente(existente.id())) {
      throw new EmailJaCadastradoException();
    }
  }

  private String corpo(Usuario usuario, String token, Instant expiraEm) {
    return """
           Olá, %s.

           Para ativar sua conta no VideoNet, abra o link abaixo:

           %s/auth/confirmacao?token=%s

           O link vale até %s. Se você não fez este cadastro, ignore este e-mail.

           Equipe VideoNet
           """
        .formatted(
            usuario.nome(),
            configuracao.urlBase(),
            token,
            FORMATO_DATA.format(expiraEm.atZone(configuracao.fusoHorario())));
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

  /**
   * @param urlBase endereço público do Auth Service, usado no link do e-mail
   * @param validade por quanto tempo o link de confirmação vale
   */
  public record Configuracao(String urlBase, Duration validade, ZoneId fusoHorario) {
    public Configuracao {
      int fim = urlBase.length();
      while (fim > 0 && urlBase.charAt(fim - 1) == '/') {
        fim--;
      }
      urlBase = urlBase.substring(0, fim);
    }
  }
}
