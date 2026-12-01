package br.com.videonet.auth.adapter.email;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import br.com.videonet.auth.usecase.notificacao.FalhaEnvioEmailException;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpEnviadorEmailTest {

  @Test
  void traduzFalhaDoSmtp() {
    JavaMailSender mailSender = mock(JavaMailSender.class);
    doThrow(new MailSendException("fora do ar"))
        .when(mailSender)
        .send(any(SimpleMailMessage.class));
    var enviador = new SmtpEnviadorEmail(mailSender, "VideoNet <a@b.com>");

    assertThatThrownBy(() -> enviador.enviar("x@y.com", "assunto", "corpo"))
        .isInstanceOf(FalhaEnvioEmailException.class)
        .hasCauseInstanceOf(MailSendException.class);
  }
}
