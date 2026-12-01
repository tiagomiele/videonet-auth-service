package br.com.videonet.auth.usecase.notificacao;

public interface EnviadorEmail {

  void enviar(String destinatario, String assunto, String corpo);
}
