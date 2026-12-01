package br.com.videonet.auth.domain.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UsuarioTest {

  private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");

  @Test
  void normalizaEmailENome() {
    Usuario usuario = Usuario.novo("  Maria  ", new Email(" Maria@Exemplo.COM "), "hash", AGORA);
    assertThat(usuario.nome()).isEqualTo("Maria");
    assertThat(usuario.email().valor()).isEqualTo("maria@exemplo.com");
    assertThat(usuario.id()).isNotNull();
    assertThat(usuario.toString()).doesNotContain("hash");
    assertThat(usuario.email()).hasToString("maria@exemplo.com");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "   ",
        "sem-arroba",
        "a@b",
        "a b@c.com",
        "a@@c.com",
        "joão@exemplo.com",
        "a@exémplo.com",
        "a@c..com",
        "a@.com"
      })
  void rejeitaEmailInvalido(String valor) {
    assertThatThrownBy(() -> new Email(valor)).isInstanceOf(RegraDeNegocioException.class);
  }

  @Test
  void rejeitaEmailLongoDemais() {
    String longo = "a".repeat(250) + "@x.com";
    assertThatThrownBy(() -> new Email(longo)).hasMessage("e-mail inválido");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "A"})
  void rejeitaNomeInvalido(String nome) {
    Email email = new Email("a@b.com");
    assertThatThrownBy(() -> Usuario.novo(nome, email, "hash", AGORA))
        .isInstanceOf(RegraDeNegocioException.class);
  }

  @Test
  void rejeitaNomeLongoDemais() {
    Email email = new Email("a@b.com");
    String nome = "x".repeat(121);
    assertThatThrownBy(() -> Usuario.novo(nome, email, "hash", AGORA))
        .hasMessageContaining("entre 2 e 120");
  }

  @ParameterizedTest
  @NullAndEmptySource
  void rejeitaHashVazio(String hash) {
    Email email = new Email("a@b.com");
    assertThatThrownBy(() -> Usuario.novo("Maria", email, hash, AGORA))
        .hasMessage("hash da senha é obrigatório");
  }
}
