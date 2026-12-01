package br.com.videonet.auth.usecase.notificacao;

/** Guarda os {@code messageId} já tratados, para o consumidor ser idempotente. */
public interface RegistroMensagensProcessadas {

  boolean jaProcessada(String messageId);

  void registrar(String messageId);
}
