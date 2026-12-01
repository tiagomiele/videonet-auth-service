package br.com.videonet.auth.adapter.email;

import br.com.videonet.auth.usecase.notificacao.EnviadorEmail;
import br.com.videonet.auth.usecase.notificacao.FalhaEnvioEmailException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

public class SmtpEnviadorEmail implements EnviadorEmail {

  private final JavaMailSender mailSender;
  private final String remetente;

  public SmtpEnviadorEmail(JavaMailSender mailSender, String remetente) {
    this.mailSender = mailSender;
    this.remetente = remetente;
  }

  @Override
  public void enviar(String destinatario, String assunto, String corpo) {
    SimpleMailMessage mensagem = new SimpleMailMessage();
    mensagem.setFrom(remetente);
    mensagem.setTo(destinatario);
    mensagem.setSubject(assunto);
    mensagem.setText(corpo);
    try {
      mailSender.send(mensagem);
    } catch (MailException e) {
      throw new FalhaEnvioEmailException(e);
    }
  }
}
