package br.com.videonet.auth.integracao;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

class AuthApiTest extends IntegracaoBase {

  @Autowired private TestRestTemplate rest;

  @Test
  void cadastraLogaEValidaTokenPeloJwks() throws Exception {
    ResponseEntity<Map> cadastro =
        rest.postForEntity(
            "/auth/cadastro",
            Map.of("nome", "Maria", "email", "Maria@Exemplo.com", "senha", "senhaForte1"),
            Map.class);
    assertThat(cadastro.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(cadastro.getBody())
        .containsEntry("email", "maria@exemplo.com")
        .doesNotContainKey("senha");

    ResponseEntity<Map> login =
        rest.postForEntity(
            "/auth/login", Map.of("email", "maria@exemplo.com", "senha", "senhaForte1"), Map.class);
    assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(login.getBody())
        .containsEntry("tokenType", "Bearer")
        .containsEntry("expiresIn", 3600);

    ResponseEntity<String> jwks = rest.getForEntity("/.well-known/jwks.json", String.class);
    assertThat(jwks.getHeaders().getCacheControl()).contains("max-age=300");
    RSAKey publica = (RSAKey) JWKSet.parse(jwks.getBody()).getKeys().get(0);
    assertThat(publica.isPrivate()).isFalse();
    Jwt jwt =
        NimbusJwtDecoder.withPublicKey(publica.toRSAPublicKey())
            .build()
            .decode((String) login.getBody().get("accessToken"));
    assertThat(jwt.getSubject()).isEqualTo(cadastro.getBody().get("id"));
  }

  @Test
  void devolveProblemDetailNosErros() {
    Map<String, String> dados =
        Map.of("nome", "João", "email", "joao@exemplo.com", "senha", "senhaForte1");
    rest.postForEntity("/auth/cadastro", dados, Map.class);

    ResponseEntity<Map> repetido = rest.postForEntity("/auth/cadastro", dados, Map.class);
    assertThat(repetido.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(repetido.getBody()).containsEntry("title", "E-mail já cadastrado");

    ResponseEntity<Map> senhaErrada =
        rest.postForEntity(
            "/auth/login", Map.of("email", "joao@exemplo.com", "senha", "errada123"), Map.class);
    assertThat(senhaErrada.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(senhaErrada.getBody()).containsEntry("detail", "e-mail ou senha inválidos");

    ResponseEntity<Map> invalido =
        rest.postForEntity(
            "/auth/cadastro", Map.of("nome", "J", "email", "x", "senha", "1"), Map.class);
    assertThat(invalido.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

    ResponseEntity<Map> regraDominio =
        rest.postForEntity(
            "/auth/cadastro",
            Map.of("nome", "Ana", "email", "ana@localhost", "senha", "senhaForte1"),
            Map.class);
    assertThat(regraDominio.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(regraDominio.getBody()).containsEntry("title", "Dados inválidos");
  }

  @Test
  void bloqueiaRotasNaoPublicas() {
    assertThat(rest.getForEntity("/auth/usuarios", String.class).getStatusCode())
        .isEqualTo(HttpStatus.FORBIDDEN);
  }
}
