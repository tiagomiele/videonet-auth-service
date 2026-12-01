package br.com.videonet.auth.usecase.usuario;

public interface CodificadorSenha {

  String codificar(String senha);

  boolean confere(String senha, String hash);
}
