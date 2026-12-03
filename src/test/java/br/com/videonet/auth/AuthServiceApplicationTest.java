package br.com.videonet.auth;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.videonet.auth.adapter.web.CorrelationIdFilter;
import br.com.videonet.auth.integracao.IntegracaoBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class AuthServiceApplicationTest extends IntegracaoBase {

  @Autowired private TestRestTemplate rest;

  @Test
  void healthRespondeUp() {
    assertThat(rest.getForObject("/actuator/health", String.class)).contains("UP");
    assertThat(rest.getForObject("/actuator/health/liveness", String.class)).contains("UP");
    assertThat(rest.getForObject("/actuator/health/readiness", String.class)).contains("UP");
  }

  @Test
  void expoeMetricasPrometheus() {
    assertThat(rest.getForObject("/actuator/prometheus", String.class))
        .contains("jvm_memory_used_bytes")
        .contains("application=\"videonet-auth-service\"");
  }

  @Test
  void publicaContratoOpenApi() {
    ResponseEntity<String> resposta = rest.getForEntity("/v3/api-docs", String.class);
    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resposta.getBody()).contains("VideoNet Auth Service");
  }

  @Test
  void devolveCorrelationIdRecebido() {
    HttpHeaders headers = new HttpHeaders();
    headers.set(CorrelationIdFilter.HEADER, "teste-123");
    ResponseEntity<String> resposta =
        rest.exchange("/actuator/health", HttpMethod.GET, new HttpEntity<>(headers), String.class);
    assertThat(resposta.getHeaders().getFirst(CorrelationIdFilter.HEADER)).isEqualTo("teste-123");
  }

  @Test
  void liberaCorsSoParaAOrigemDaPaginaDaDemo() {
    HttpHeaders permitida = new HttpHeaders();
    permitida.setOrigin("http://localhost:8082");
    permitida.setAccessControlRequestMethod(HttpMethod.POST);
    permitida.setAccessControlRequestHeaders(java.util.List.of("Content-Type"));
    ResponseEntity<String> ok =
        rest.exchange("/auth/login", HttpMethod.OPTIONS, new HttpEntity<>(permitida), String.class);
    assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();
    assertThat(ok.getHeaders().getAccessControlAllowOrigin()).isEqualTo("http://localhost:8082");

    HttpHeaders outra = new HttpHeaders();
    outra.setOrigin("http://malicioso.example");
    outra.setAccessControlRequestMethod(HttpMethod.POST);
    ResponseEntity<String> negada =
        rest.exchange("/auth/login", HttpMethod.OPTIONS, new HttpEntity<>(outra), String.class);
    assertThat(negada.getStatusCode().value()).isEqualTo(403);

    HttpHeaders login = new HttpHeaders();
    login.setOrigin("http://localhost:8082");
    login.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
    ResponseEntity<String> resposta =
        rest.exchange("/auth/login", HttpMethod.POST, new HttpEntity<>("{}", login), String.class);
    assertThat(resposta.getHeaders().getAccessControlExposeHeaders()).contains("Retry-After");
    assertThat(negada.getHeaders().getAccessControlAllowOrigin()).isNull();
  }
}
