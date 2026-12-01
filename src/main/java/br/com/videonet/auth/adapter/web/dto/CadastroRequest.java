package br.com.videonet.auth.adapter.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroRequest(
    @Schema(example = "Maria Silva") @NotBlank @Size(min = 2, max = 120) String nome,
    @Schema(example = "maria@exemplo.com") @NotBlank @Email @Size(max = 254) String email,
    @Schema(example = "senhaForte123") @NotBlank @Size(min = 8, max = 72) String senha) {

  @Override
  public String toString() {
    return "CadastroRequest[nome=" + nome + ", email=" + email + "]";
  }
}
