package br.com.videonet.auth.usecase.usuario;

import br.com.videonet.auth.domain.usuario.Usuario;

public interface EmissorToken {

  TokenEmitido emitir(Usuario usuario);

  record TokenEmitido(String valor, long expiraEmSegundos) {}
}
