package br.com.videonet.auth.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import br.com.videonet.auth.usecase.mensageria.Mensagem;
import br.com.videonet.auth.usecase.notificacao.NotificacaoErroPayload;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;

class NotificacaoErroTest extends IntegracaoBase {

  @Autowired private RabbitTemplate rabbit;
  @Autowired private RabbitAdmin admin;

  @Value("${teste.mailpit.api}")
  private String mailpit;

  @Test
  void enviaEmailUmaVezMesmoComMensagemRepetida() {
    String destinatario = "erro-" + UUID.randomUUID() + "@exemplo.com";
    var mensagem =
        Mensagem.nova(
            NotificacaoErroPayload.TIPO,
            "corr-" + UUID.randomUUID(),
            new NotificacaoErroPayload(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                destinatario,
                "ferias.mp4",
                "arquivo corrompido"));

    publicar(mensagem);
    publicar(mensagem);

    await().atMost(Duration.ofSeconds(20)).until(() -> totalPara(destinatario) == 1);
    await().during(Duration.ofSeconds(2)).until(() -> totalPara(destinatario) == 1);
    Map<?, ?> email =
        (Map<?, ?>)
            ((java.util.List<?>) buscar("/search?query=to:" + destinatario).get("messages")).get(0);
    assertThat(email.get("Subject")).isEqualTo("VideoNet: erro ao processar \"ferias.mp4\"");
  }

  @Test
  void mensagemInvalidaVaiParaDlqDepoisDosRetries() {
    admin.purgeQueue("video.notificacao.dlq");
    var invalida =
        Mensagem.nova(
            NotificacaoErroPayload.TIPO,
            "corr",
            new NotificacaoErroPayload("v", "u", "email-invalido", "x.mp4", "erro"));

    publicar(invalida);

    await()
        .atMost(Duration.ofSeconds(20))
        .until(() -> admin.getQueueInfo("video.notificacao.dlq").getMessageCount() == 1);
  }

  private void publicar(Mensagem<NotificacaoErroPayload> mensagem) {
    rabbit.convertAndSend(
        "videonet.notificacoes",
        "video.notificacao",
        mensagem,
        m -> {
          // Simula o produtor (Video Service), cujo __TypeId__ não existe neste serviço.
          m.getMessageProperties().setHeader("__TypeId__", "br.com.videonet.video.Outra");
          m.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
          return m;
        });
  }

  private int totalPara(String destinatario) {
    return ((Number) buscar("/search?query=to:" + destinatario).get("messages_count")).intValue();
  }

  private Map<?, ?> buscar(String caminho) {
    return RestClient.create(mailpit).get().uri(caminho).retrieve().body(Map.class);
  }
}
