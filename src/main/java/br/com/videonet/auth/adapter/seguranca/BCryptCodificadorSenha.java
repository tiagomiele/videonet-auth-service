package br.com.videonet.auth.adapter.seguranca;

import br.com.videonet.auth.usecase.usuario.CodificadorSenha;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class BCryptCodificadorSenha implements CodificadorSenha {

  private final BCryptPasswordEncoder encoder;

  public BCryptCodificadorSenha(int custo) {
    this.encoder = new BCryptPasswordEncoder(custo);
  }

  @Override
  public String codificar(String senha) {
    return encoder.encode(senha);
  }

  @Override
  public boolean confere(String senha, String hash) {
    return encoder.matches(senha, hash);
  }
}
