package br.com.videonet.auth.usecase.usuario;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Token aleatório do link de confirmação; no banco fica só o SHA-256 dele. */
final class TokenConfirmacao {

  private static final SecureRandom ALEATORIO = new SecureRandom();
  private static final int BYTES = 32;

  private TokenConfirmacao() {}

  static String gerar() {
    byte[] bytes = new byte[BYTES];
    ALEATORIO.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  static String hash(String token) {
    try {
      MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(sha256.digest(token.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 indisponível", e);
    }
  }
}
