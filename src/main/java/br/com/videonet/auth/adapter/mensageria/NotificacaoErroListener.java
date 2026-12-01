package br.com.videonet.auth.adapter.mensageria;

import br.com.videonet.auth.adapter.web.CorrelationIdFilter;
import br.com.videonet.auth.usecase.mensageria.Mensagem;
import br.com.videonet.auth.usecase.notificacao.NotificacaoErroPayload;
import br.com.videonet.auth.usecase.notificacao.NotificarErroProcessamento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consome {@code video.notificacao}. O ack só acontece quando o método termina sem erro; as falhas
 * passam pelo retry do listener e, esgotadas as tentativas, a mensagem vai para a DLQ.
 */
@Component
public class NotificacaoErroListener {

  private static final Logger LOG = LoggerFactory.getLogger(NotificacaoErroListener.class);

  private final NotificarErroProcessamento notificarErro;

  public NotificacaoErroListener(NotificarErroProcessamento notificarErro) {
    this.notificarErro = notificarErro;
  }

  @RabbitListener(queues = "${videonet.mensageria.fila-notificacao}")
  public void receber(Mensagem<NotificacaoErroPayload> mensagem) {
    MDC.put(CorrelationIdFilter.MDC_KEY, mensagem.correlationId());
    try {
      if (notificarErro.executar(mensagem)) {
        LOG.info(
            "E-mail de erro enviado (messageId={}, videoId={})",
            mensagem.messageId(),
            mensagem.payload().videoId());
      } else {
        LOG.info("Mensagem repetida ignorada (messageId={})", mensagem.messageId());
      }
    } finally {
      MDC.remove(CorrelationIdFilter.MDC_KEY);
    }
  }
}
