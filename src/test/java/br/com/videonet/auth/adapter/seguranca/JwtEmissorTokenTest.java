package br.com.videonet.auth.adapter.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.Usuario;
import br.com.videonet.auth.infrastructure.seguranca.ChavesRsa;
import com.nimbusds.jose.jwk.RSAKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

class JwtEmissorTokenTest {

  @Test
  void emiteTokenRs256VerificavelPelaChavePublica() throws Exception {
    RSAKey chave = ChavesRsa.gerar();
    Instant agora = Instant.now();
    var emissor =
        new JwtEmissorToken(
            chave,
            "videonet-auth-service",
            "videonet",
            Duration.ofHours(1),
            Clock.fixed(agora, ZoneOffset.UTC));
    Usuario usuario = Usuario.novo("Maria", new Email("maria@exemplo.com"), "h", agora);

    var token = emissor.emitir(usuario);
    Jwt jwt = NimbusJwtDecoder.withPublicKey(chave.toRSAPublicKey()).build().decode(token.valor());

    assertThat(token.expiraEmSegundos()).isEqualTo(3600);
    assertThat(jwt.getHeaders())
        .containsEntry("alg", "RS256")
        .containsEntry("kid", chave.getKeyID());
    assertThat(jwt.getSubject()).isEqualTo(usuario.id().toString());
    assertThat(jwt.getClaimAsString("iss")).isEqualTo("videonet-auth-service");
    assertThat(jwt.getAudience()).containsExactly("videonet");
    assertThat(jwt.getClaimAsString("email")).isEqualTo("maria@exemplo.com");
    assertThat(jwt.getClaimAsString("nome")).isEqualTo("Maria");
    assertThat(jwt.getExpiresAt())
        .isEqualTo(agora.plusSeconds(3600).truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
  }
}
