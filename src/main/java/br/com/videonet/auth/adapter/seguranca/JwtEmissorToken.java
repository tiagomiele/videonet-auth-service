package br.com.videonet.auth.adapter.seguranca;

import br.com.videonet.auth.domain.usuario.Usuario;
import br.com.videonet.auth.usecase.usuario.EmissorToken;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Emite JWT RS256 assinados com a chave privada do Auth Service. */
public class JwtEmissorToken implements EmissorToken {

  private final JwtEncoder encoder;
  private final String kid;
  private final String emissor;
  private final String audiencia;
  private final Duration validade;
  private final Clock relogio;

  public JwtEmissorToken(
      RSAKey chave, String emissor, String audiencia, Duration validade, Clock relogio) {
    this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(chave)));
    this.kid = chave.getKeyID();
    this.emissor = emissor;
    this.audiencia = audiencia;
    this.validade = validade;
    this.relogio = relogio;
  }

  @Override
  public TokenEmitido emitir(Usuario usuario) {
    Instant agora = relogio.instant();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer(emissor)
            .audience(List.of(audiencia))
            .subject(usuario.id().toString())
            .issuedAt(agora)
            .expiresAt(agora.plus(validade))
            .claim("email", usuario.email().valor())
            .claim("nome", usuario.nome())
            .build();
    JwsHeader cabecalho = JwsHeader.with(SignatureAlgorithm.RS256).keyId(kid).type("JWT").build();
    String token = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    return new TokenEmitido(token, validade.toSeconds());
  }
}
