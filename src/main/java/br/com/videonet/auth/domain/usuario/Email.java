package br.com.videonet.auth.domain.usuario;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * E-mail normalizado (sem espaços nas pontas e em minúsculas). Só aceita ASCII: o envio SMTP não
 * converte domínios internacionalizados.
 */
public record Email(String valor) {

  private static final int TAMANHO_MAXIMO = 254;
  private static final Pattern FORMATO =
      Pattern.compile(
          "^[\\x21-\\x7E&&[^@]]++@(?:[\\x21-\\x7E&&[^@.]]++\\.)++[\\x21-\\x7E&&[^@.]]++$");

  public Email {
    if (valor == null || valor.isBlank()) {
      throw new RegraDeNegocioException("e-mail é obrigatório");
    }
    valor = valor.trim().toLowerCase(Locale.ROOT);
    if (valor.length() > TAMANHO_MAXIMO || !FORMATO.matcher(valor).matches()) {
      throw new RegraDeNegocioException("e-mail inválido");
    }
  }

  @Override
  public String toString() {
    return valor;
  }
}
