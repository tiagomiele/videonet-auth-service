package br.com.videonet.auth.infrastructure.seguranca;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

/** Carrega a chave RSA de assinatura (PEM PKCS#8) ou gera uma temporária. */
public final class ChavesRsa {

  private static final int TAMANHO_CHAVE = 2048;
  private static final String MARCADORES_PEM = "-----(BEGIN|END) [A-Z ]+-----";

  private ChavesRsa() {}

  public static RSAKey carregar(String pem) {
    try {
      String base64 = pem.replaceAll(MARCADORES_PEM, "").replaceAll("\\s", "");
      KeyFactory fabrica = KeyFactory.getInstance("RSA");
      RSAPrivateCrtKey privada =
          (RSAPrivateCrtKey)
              fabrica.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
      RSAPublicKey publica =
          (RSAPublicKey)
              fabrica.generatePublic(
                  new RSAPublicKeySpec(privada.getModulus(), privada.getPublicExponent()));
      return montar(publica, privada);
    } catch (GeneralSecurityException | IllegalArgumentException | ClassCastException e) {
      throw new IllegalStateException(
          "JWT_CHAVE_PRIVADA inválida: esperado RSA em PEM PKCS#8 (BEGIN PRIVATE KEY)", e);
    }
  }

  public static RSAKey gerar() {
    try {
      KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
      gerador.initialize(TAMANHO_CHAVE);
      var par = gerador.generateKeyPair();
      return montar((RSAPublicKey) par.getPublic(), (RSAPrivateCrtKey) par.getPrivate());
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("Não foi possível gerar a chave RSA", e);
    }
  }

  private static RSAKey montar(RSAPublicKey publica, RSAPrivateCrtKey privada) {
    try {
      RSAKey semKid = new RSAKey.Builder(publica).privateKey(privada).build();
      return new RSAKey.Builder(semKid)
          .keyUse(KeyUse.SIGNATURE)
          .keyID(semKid.computeThumbprint().toString())
          .build();
    } catch (JOSEException e) {
      throw new IllegalStateException("Não foi possível calcular o kid da chave RSA", e);
    }
  }
}
