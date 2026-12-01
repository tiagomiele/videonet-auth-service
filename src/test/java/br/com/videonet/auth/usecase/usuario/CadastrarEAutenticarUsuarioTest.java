package br.com.videonet.auth.usecase.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.RegraDeNegocioException;
import br.com.videonet.auth.domain.usuario.Usuario;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CadastrarEAutenticarUsuarioTest {

  private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");

  private FakeUsuarios fake;
  private CadastrarUsuario cadastrar;
  private AutenticarUsuario autenticar;

  @BeforeEach
  void preparar() {
    fake = new FakeUsuarios();
    cadastrar = new CadastrarUsuario(fake, fake, Clock.fixed(AGORA, ZoneOffset.UTC));
    EmissorToken emissor = u -> new EmissorToken.TokenEmitido("token-" + u.id(), 3600);
    autenticar = new AutenticarUsuario(fake, fake, emissor);
  }

  @Test
  void cadastraComSenhaCodificada() {
    Usuario usuario = cadastrar.executar(comando("Maria@Exemplo.com", "senhaForte1"));
    assertThat(usuario.senhaHash()).isEqualTo("hash:senhaForte1");
    assertThat(usuario.criadoEm()).isEqualTo(AGORA);
    assertThat(fake.buscarPorId(usuario.id())).contains(usuario);
    assertThat(comando("a@b.com", "segredo123").toString()).doesNotContain("segredo123");
  }

  @Test
  void rejeitaEmailRepetidoIgnorandoMaiusculas() {
    cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    var repetido = comando("MARIA@exemplo.com", "outraSenha1");
    assertThatThrownBy(() -> cadastrar.executar(repetido))
        .isInstanceOf(EmailJaCadastradoException.class);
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
  void autenticaComEmailEmQualquerCaixa() {
    Usuario usuario = cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    var token = autenticar.executar("MARIA@exemplo.com", "senhaForte1");
    assertThat(token.valor()).isEqualTo("token-" + usuario.id());
    assertThat(token.expiraEmSegundos()).isEqualTo(3600);
  }

  @Test
  void mesmaRespostaParaSenhaErradaEEmailInexistente() {
    cadastrar.executar(comando("maria@exemplo.com", "senhaForte1"));
    assertThatThrownBy(() -> autenticar.executar("maria@exemplo.com", "errada123"))
        .isInstanceOf(CredenciaisInvalidasException.class)
        .hasMessage("e-mail ou senha inválidos");
    int antes = fake.comparacoes;
    assertThatThrownBy(() -> autenticar.executar("ninguem@exemplo.com", "senhaForte1"))
        .isInstanceOf(CredenciaisInvalidasException.class);
    assertThat(fake.comparacoes).as("compara o hash mesmo sem usuário").isEqualTo(antes + 1);
    assertThatThrownBy(() -> autenticar.executar("invalido", "x"))
        .isInstanceOf(CredenciaisInvalidasException.class);
    assertThatThrownBy(() -> autenticar.executar("maria@exemplo.com", null))
        .isInstanceOf(CredenciaisInvalidasException.class);
  }

  @Test
  void rejeitaSenhaComSufixoAlemDos72Bytes() {
    String senha72 = "s".repeat(72);
    cadastrar.executar(comando("maria@exemplo.com", senha72));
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
        new AutenticarUsuario(truncando, truncando, u -> new EmissorToken.TokenEmitido("t", 1));
    assertThat(login.executar("maria@exemplo.com", senha72).valor()).isEqualTo("t");
    assertThatThrownBy(() -> login.executar("maria@exemplo.com", senha72 + "x"))
        .isInstanceOf(CredenciaisInvalidasException.class);
  }

  private static CadastrarUsuario.Comando comando(String email, String senha) {
    return new CadastrarUsuario.Comando("Maria", email, senha);
  }
}
