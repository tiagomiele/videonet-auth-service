package br.com.videonet.auth.adapter.web.dto;

import br.com.videonet.auth.usecase.usuario.EmissorToken.TokenEmitido;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

  public static TokenResponse de(TokenEmitido token) {
    return new TokenResponse(token.valor(), "Bearer", token.expiraEmSegundos());
  }
}
