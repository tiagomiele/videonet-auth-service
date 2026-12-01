package br.com.videonet.auth.integracao;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.client.RestClient;

class AuthApiTest extends IntegracaoBase {

  private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

  @Autowired private TestRestTemplate rest;

  @Value("${teste.mailpit.api}")
  private String mailpit;

  @Test
  void cadastraConfirmaLogaEValidaTokenPeloJwks() throws Exception {
    String email = unico();
    ResponseEntity<Map> cadastro = cadastrar(email.toUpperCase(), "senhaForte1");
    assertThat(cadastro.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(cadastro.getBody())
        .containsEntry("email", email)
        .containsEntry("emailConfirmado", false)
        .doesNotContainKey("senha");

    ResponseEntity<Map> antes = login(email, "senhaForte1");
    assertThat(antes.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

    ResponseEntity<String> confirmacao =
        rest.getForEntity("/auth/confirmacao?token=" + tokenEnviadoPara(email), String.class);
    assertThat(confirmacao.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(confirmacao.getBody()).contains("E-mail confirmado");

    ResponseEntity<Map> login = login(email, "senhaForte1");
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
    String email = unico();
    cadastrar(email, "senhaForte1");

    ResponseEntity<Map> repetido = cadastrar(email, "senhaForte1");
    assertThat(repetido.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(repetido.getBody()).containsEntry("title", "E-mail já cadastrado");

    ResponseEntity<Map> senhaErrada = login(email, "errada123");
    assertThat(senhaErrada.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(senhaErrada.getBody()).containsEntry("detail", "e-mail ou senha inválidos");

    ResponseEntity<Map> invalido =
        rest.postForEntity(
            "/auth/cadastro", Map.of("nome", "J", "email", "x", "senha", "1"), Map.class);
    assertThat(invalido.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

    ResponseEntity<Map> regraDominio = cadastrar("ana@localhost", "senhaForte1");
    assertThat(regraDominio.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(regraDominio.getBody()).containsEntry("title", "Dados inválidos");

    ResponseEntity<Map> linkInvalido =
        rest.getForEntity("/auth/confirmacao?token=nao-existe", Map.class);
    assertThat(linkInvalido.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void bloqueiaLoginDepoisDeCincoFalhas() {
    String email = unico();
    cadastrar(email, "senhaForte1");
    rest.getForEntity("/auth/confirmacao?token=" + tokenEnviadoPara(email), String.class);

    for (int i = 0; i < 5; i++) {
      assertThat(login(email, "errada123").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
    ResponseEntity<Map> bloqueado = login(email, "senhaForte1");

    assertThat(bloqueado.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    assertThat(Long.parseLong(bloqueado.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)))
        .isBetween(1L, 900L);
  }

  @Test
  void bloqueiaRotasNaoPublicas() {
    assertThat(rest.getForEntity("/auth/usuarios", String.class).getStatusCode())
        .isEqualTo(HttpStatus.FORBIDDEN);
  }

  private ResponseEntity<Map> cadastrar(String email, String senha) {
    return rest.postForEntity(
        "/auth/cadastro", Map.of("nome", "Maria", "email", email, "senha", senha), Map.class);
  }

  private ResponseEntity<Map> login(String email, String senha) {
    return rest.postForEntity("/auth/login", Map.of("email", email, "senha", senha), Map.class);
  }

  private String tokenEnviadoPara(String email) {
    RestClient mail = RestClient.create(mailpit);
    Map<?, ?> busca =
        Awaitility.await()
            .until(
                () -> mail.get().uri("/search?query=to:" + email).retrieve().body(Map.class),
                b -> ((Number) b.get("messages_count")).intValue() > 0);
    String id = (String) ((Map<?, ?>) ((List<?>) busca.get("messages")).get(0)).get("ID");
    Map<?, ?> mensagem = mail.get().uri("/message/" + id).retrieve().body(Map.class);
    Matcher m = TOKEN.matcher((String) mensagem.get("Text"));
    assertThat(m.find()).isTrue();
    return m.group(1);
  }

  private static String unico() {
    return "u-" + UUID.randomUUID() + "@exemplo.com";
  }
}
