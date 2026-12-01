package br.com.videonet.auth.infrastructure.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class ChavesRsaTest {

  @Test
  void geraChaveComKidEUsoDeAssinatura() throws Exception {
    RSAKey chave = ChavesRsa.gerar();
    assertThat(chave.isPrivate()).isTrue();
    assertThat(chave.getKeyUse()).isEqualTo(KeyUse.SIGNATURE);
    assertThat(chave.getKeyID()).isEqualTo(chave.computeThumbprint().toString());
  }

  @Test
  void carregaPemPkcs8ComOMesmoKid() throws Exception {
    RSAKey original = ChavesRsa.gerar();
    String base64 =
        Base64.getMimeEncoder(64, "\n".getBytes())
            .encodeToString(original.toPrivateKey().getEncoded());
    String tipo = "PRIVATE" + " KEY";
    String pem = "-----BEGIN " + tipo + "-----\n" + base64 + "\n-----END " + tipo + "-----\n";

    RSAKey carregada = ChavesRsa.carregar(pem);

    assertThat(carregada.getKeyID()).isEqualTo(original.getKeyID());
    assertThat(carregada.toRSAPublicKey()).isEqualTo(original.toRSAPublicKey());
  }

  @Test
  void rejeitaPemInvalido() {
    assertThatThrownBy(() -> ChavesRsa.carregar("nao é uma chave"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("JWT_CHAVE_PRIVADA inválida");
  }
}
