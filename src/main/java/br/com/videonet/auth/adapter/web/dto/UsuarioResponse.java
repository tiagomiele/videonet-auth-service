package br.com.videonet.auth.adapter.web.dto;

import br.com.videonet.auth.domain.usuario.Usuario;
import java.util.UUID;

public record UsuarioResponse(UUID id, String nome, String email, boolean emailConfirmado) {

  public static UsuarioResponse de(Usuario usuario) {
    return new UsuarioResponse(
        usuario.id(), usuario.nome(), usuario.email().valor(), usuario.emailConfirmado());
  }
}
