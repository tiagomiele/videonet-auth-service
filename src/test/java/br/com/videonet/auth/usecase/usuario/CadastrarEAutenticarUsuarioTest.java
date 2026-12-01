package br.com.videonet.auth.usecase.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.videonet.auth.domain.usuario.ConfirmacaoEmail;
import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.RegraDeNegocioException;
import br.com.videonet.auth.domain.usuario.Usuario;
import br.com.videonet.auth.usecase.notificacao.EnviadorEmail;
import br.com.videonet.auth.usecase.notificacao.FalhaEnvioEmailException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CadastrarEAutenticarUsuarioTest {

  private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");
  private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

  private final List<String> corpos = new ArrayList<>();
  private FakeUsuarios fake;
  private MutableClock relogio;
  private boolean smtpFora;
  private CadastrarUsuario cadastrar;
  private ConfirmarEmail confirmar;
  private AutenticarUsuario autenticar;

  @BeforeEach
  void preparar() {
    fake = new FakeUsuarios();
    relogio = new MutableClock(AGORA);
    EnviadorEmail enviador =
        (para, assunto, corpo) -> {
          if (smtpFora) {
            throw new FalhaEnvioEmailException(new IllegalStateException("smtp fora"));
          }
          corpos.add(corpo);
        };
    var configuracao =
        new CadastrarUsuario.Configuracao(
            "http://auth.local", Duration.ofHours(24), ZoneId.of("America/Sao_Paulo"));
    cadastrar =
        new CadastrarUsuario(fake, fake.confirmacoesEmail, fake, enviador, relogio, configuracao);
    confirmar = new ConfirmarEmail(fake, fake.confirmacoesEmail, relogio);
    EmissorToken emissor = u -> new EmissorToken.TokenEmitido("token-" + u.id(), 3600);
    autenticar = new AutenticarUsuario(fake, fake, emissor, fake);
  }

  @Test
  void cadastraPendenteEEnviaLinkDeConfirmacao() {
    Usuario usuario = cadastrar.executar(comando("Maria@Exemplo.com", "senhaForte1"));

    assertThat(usuario.senhaHash()).isEqualTo("hash:senhaForte1");
    assertThat(usuario.emailConfirmado()).isFalse();
    assertThat(corpos.get(0))
        .contains("Olá, Maria.")
        .contains("http://auth.local/auth/confirmacao?token=")
        .contains("02/12/2026 09:00");
    String token = token();
    assertThat(fake.confirmacoes.get(usuario.id()).tokenHash()).isNotEqualTo(token).hasSize(64);
    assertThat(comando("a@b.com", "segredo123").toString()).doesNotContain("segredo123");
  }

  @Test
  void confirmaEmailELiberaLogin() {
    Usuario usuario = cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    assertThatThrownBy(() -> autenticar.executar("maria@exemplo.com", "senhaForte1", "ip"))
        .isInstanceOf(EmailNaoConfirmadoException.class);

    confirmar.executar(token());

    assertThat(fake.buscarPorId(usuario.id()).orElseThrow().emailConfirmadoEm()).isEqualTo(AGORA);
    assertThat(fake.confirmacoes).isEmpty();
    var token = autenticar.executar("MARIA@exemplo.com", "senhaForte1", "ip");
    assertThat(token.valor()).isEqualTo("token-" + usuario.id());
    String link = token();
    assertThatThrownBy(() -> confirmar.executar(link))
        .as("link de uso único")
        .isInstanceOf(LinkConfirmacaoInvalidoException.class);
  }

  @Test
  void rejeitaLinkVencidoOuVazio() {
    cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    relogio.avancar(Duration.ofHours(24));
    String token = token();
    assertThatThrownBy(() -> confirmar.executar(token))
        .isInstanceOf(LinkConfirmacaoInvalidoException.class);
    assertThatThrownBy(() -> confirmar.executar(" "))
        .isInstanceOf(LinkConfirmacaoInvalidoException.class);
    assertThatThrownBy(() -> confirmar.executar(null))
        .isInstanceOf(LinkConfirmacaoInvalidoException.class);
  }

  @Test
  void emailPendenteSoFicaLivreDepoisQueOLinkVence() {
    Usuario primeiro = cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    var repetido = comando("MARIA@exemplo.com", "outraSenha1");
    assertThatThrownBy(() -> cadastrar.executar(repetido))
        .isInstanceOf(EmailJaCadastradoException.class);

    relogio.avancar(Duration.ofHours(25));
    Usuario segundo = cadastrar.executar(repetido);

    assertThat(fake.buscarPorId(primeiro.id())).isEmpty();
    assertThat(fake.buscarPorId(segundo.id())).isPresent();
  }

  @Test
  void emailConfirmadoNuncaFicaLivre() {
    cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    confirmar.executar(token());
    relogio.avancar(Duration.ofDays(30));
    var repetido = comando("maria@exemplo.com", "outraSenha1");
    assertThatThrownBy(() -> cadastrar.executar(repetido))
        .isInstanceOf(EmailJaCadastradoException.class);
  }

  @Test
  void confirmacaoConcorrenteNaoPerdeAConta() {
    Usuario pendente = cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    // O outro cadastro leu o usuário pendente; a confirmação terminou antes dele ver o token.
    confirmar.executar(token());
    var cadastroAtrasado =
        new CadastrarUsuario(
            new FakeUsuarios() {
              @Override
              public Optional<Usuario> buscarPorEmail(Email email) {
                return Optional.of(pendente);
              }

              @Override
              public boolean removerPendente(UUID id) {
                return fake.removerPendente(id);
              }
            },
            fake.confirmacoesEmail,
            fake,
            (para, assunto, corpo) -> {},
            relogio,
            new CadastrarUsuario.Configuracao("http://x", Duration.ofHours(24), ZoneId.of("UTC")));
    var repetido = comando("maria@exemplo.com", "outraSenha1");

    assertThatThrownBy(() -> cadastroAtrasado.executar(repetido))
        .isInstanceOf(EmailJaCadastradoException.class);
    assertThat(fake.buscarPorId(pendente.id()).orElseThrow().emailConfirmado()).isTrue();
  }

  @Test
  void linkDeUsuarioRemovidoNaoConfirma() {
    Usuario usuario = cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    String link = token();
    fake.removerPendente(usuario.id());
    fake.confirmacoesEmail.salvar(
        new ConfirmacaoEmail(usuario.id(), hash(link), AGORA.plusSeconds(60)));
    assertThatThrownBy(() -> confirmar.executar(link))
        .isInstanceOf(LinkConfirmacaoInvalidoException.class);
  }

  private static String hash(String token) {
    return TokenConfirmacao.hash(token);
  }

  @Test
  void urlBaseSemBarraFinal() {
    var configuracao =
        new CadastrarUsuario.Configuracao(
            "http://auth.local//", Duration.ofHours(1), ZoneId.of("UTC"));
    assertThat(configuracao.urlBase()).isEqualTo("http://auth.local");
  }

  @Test
  void desfazCadastroQuandoOEmailNaoSai() {
    smtpFora = true;
    var comando = comando("maria@exemplo.com", "senhaForte1");
    assertThatThrownBy(() -> cadastrar.executar(comando))
        .isInstanceOf(FalhaEnvioEmailException.class);
    assertThat(fake.buscarPorEmail(new Email("maria@exemplo.com"))).isEmpty();
    assertThat(fake.confirmacoes).isEmpty();
  }

  @Test
  void rejeitaSenhaFora() {
    var curta = comando("a@b.com", "1234567");
    var nula = comando("a@b.com", null);
    var longa = comando("a@b.com", "ç".repeat(37));
    assertThatThrownBy(() -> cadastrar.executar(curta))
        .isInstanceOf(RegraDeNegocioException.class)
        .hasMessageContaining("pelo menos 8");
    assertThatThrownBy(() -> cadastrar.executar(nula)).isInstanceOf(RegraDeNegocioException.class);
    assertThatThrownBy(() -> cadastrar.executar(longa)).hasMessageContaining("72 bytes");
  }

  @Test
  void mesmaRespostaParaSenhaErradaEEmailInexistente() {
    cadastrarConfirmado("maria@exemplo.com", "senhaForte1");
    assertThatThrownBy(() -> autenticar.executar("maria@exemplo.com", "errada123", "ip"))
        .isInstanceOf(CredenciaisInvalidasException.class)
        .hasMessage("e-mail ou senha inválidos");
    int antes = fake.comparacoes;
    assertThatThrownBy(() -> autenticar.executar("ninguem@exemplo.com", "senhaForte1", "ip"))
        .isInstanceOf(CredenciaisInvalidasException.class);
    assertThat(fake.comparacoes).as("compara o hash mesmo sem usuário").isEqualTo(antes + 1);
    assertThatThrownBy(() -> autenticar.executar("invalido", "x", "ip"))
        .isInstanceOf(CredenciaisInvalidasException.class);
    assertThatThrownBy(() -> autenticar.executar(null, null, "ip"))
        .isInstanceOf(CredenciaisInvalidasException.class);
  }

  @Test
  void bloqueiaDepoisDoLimiteEZeraNoSucesso() {
    cadastrarConfirmado("maria@exemplo.com", "senhaForte1");
    fake.limiteFalhas = 2;

    autenticar.executar("maria@exemplo.com", "senhaForte1", "ip");
    falharLogin("Maria@Exemplo.com");
    assertThat(fake.falhas).containsEntry("maria@exemplo.com", 1);
    autenticar.executar("maria@exemplo.com", "senhaForte1", "ip");
    assertThat(fake.falhas).isEmpty();

    falharLogin("maria@exemplo.com");
    falharLogin("maria@exemplo.com");
    assertThatThrownBy(() -> autenticar.executar("maria@exemplo.com", "senhaForte1", "ip"))
        .isInstanceOf(TentativasExcedidasException.class)
        .satisfies(
            e ->
                assertThat(((TentativasExcedidasException) e).espera())
                    .isEqualTo(Duration.ofMinutes(15)));
  }

  @Test
  void rejeitaSenhaComSufixoAlemDos72Bytes() {
    String senha72 = "s".repeat(72);
    cadastrarConfirmado("maria@exemplo.com", senha72);
    // Simula o BCrypt, que compara só os 72 primeiros bytes.
    FakeUsuarios truncando =
        new FakeUsuarios() {
          @Override
          public boolean confere(String senha, String hash) {
            return super.confere(senha.substring(0, Math.min(72, senha.length())), hash);
          }
        };
    truncando.salvar(fake.buscarPorEmail(new Email("maria@exemplo.com")).orElseThrow());
    var login =
        new AutenticarUsuario(
            truncando, truncando, u -> new EmissorToken.TokenEmitido("t", 1), truncando);
    assertThat(login.executar("maria@exemplo.com", senha72, "ip").valor()).isEqualTo("t");
    assertThatThrownBy(() -> login.executar("maria@exemplo.com", senha72 + "x", "ip"))
        .isInstanceOf(CredenciaisInvalidasException.class);
  }

  private void falharLogin(String email) {
    assertThatThrownBy(() -> autenticar.executar(email, "errada123", "ip"))
        .isInstanceOf(CredenciaisInvalidasException.class);
  }

  private void cadastrarConfirmado(String email, String senha) {
    cadastrar.executar(comando(email, senha));
    confirmar.executar(token());
  }

  private String token() {
    Matcher m = TOKEN.matcher(corpos.get(corpos.size() - 1));
    assertThat(m.find()).isTrue();
    return m.group(1);
  }

  private static CadastrarUsuario.Comando comando(String email, String senha) {
    return new CadastrarUsuario.Comando("Maria", email, senha);
  }

  private static final class MutableClock extends Clock {
    private Instant agora;

    MutableClock(Instant agora) {
      this.agora = agora;
    }

    void avancar(Duration duracao) {
      agora = agora.plus(duracao);
    }

    @Override
    public Instant instant() {
      return agora;
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }
  }
}
