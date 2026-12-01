package br.com.videonet.auth.usecase.notificacao;

public interface EnviadorEmail {

  /**
   * @throws FalhaEnvioEmailException se o servidor de e-mail recusar ou estiver fora do ar
   */
  void enviar(String destinatario, String assunto, String corpo);
}
