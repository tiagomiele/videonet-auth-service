package br.com.videonet.auth.adapter.web;

import com.nimbusds.jose.jwk.JWKSet;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação")
@RestController
public class JwksController {

  private final Map<String, Object> jwksPublico;

  /** Recebe o conjunto de chaves e publica só a parte pública. */
  public JwksController(JWKSet chaves) {
    this.jwksPublico = chaves.toPublicJWKSet().toJSONObject();
  }

  @Operation(summary = "Chaves públicas para validar os tokens (JWKS)")
  @GetMapping("/.well-known/jwks.json")
  public ResponseEntity<Map<String, Object>> jwks() {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePublic())
        .body(jwksPublico);
  }
}
