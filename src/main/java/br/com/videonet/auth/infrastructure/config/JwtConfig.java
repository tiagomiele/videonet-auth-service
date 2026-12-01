package br.com.videonet.auth.infrastructure.config;

import br.com.videonet.auth.adapter.seguranca.JwtEmissorToken;
import br.com.videonet.auth.infrastructure.seguranca.ChavesRsa;
import br.com.videonet.auth.usecase.usuario.EmissorToken;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JwtConfig {

  private static final Logger LOG = LoggerFactory.getLogger(JwtConfig.class);

  @Bean
  RSAKey chaveAssinatura(@Value("${videonet.jwt.chave-privada:}") String pem) {
    if (pem.isBlank()) {
      LOG.warn(
          "JWT_CHAVE_PRIVADA não definida: usando chave RSA temporária. Os tokens deixam de valer"
              + " ao reiniciar, e várias réplicas precisam da mesma chave.");
      return ChavesRsa.gerar();
    }
    return ChavesRsa.carregar(pem);
  }

  @Bean
  JWKSet jwkSet(RSAKey chaveAssinatura) {
    return new JWKSet(chaveAssinatura);
  }

  @Bean
  EmissorToken emissorToken(
      RSAKey chaveAssinatura,
      @Value("${videonet.jwt.emissor}") String emissor,
      @Value("${videonet.jwt.audiencia}") String audiencia,
      @Value("${videonet.jwt.validade}") Duration validade,
      Clock relogio) {
    return new JwtEmissorToken(chaveAssinatura, emissor, audiencia, validade, relogio);
  }
}
