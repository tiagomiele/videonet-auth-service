package br.com.videonet.auth.adapter.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @Schema(example = "maria@exemplo.com") @NotBlank String email,
    @Schema(example = "senhaForte123") @NotBlank String senha) {

  @Override
  public String toString() {
    return "LoginRequest[email=" + email + "]";
  }
}
