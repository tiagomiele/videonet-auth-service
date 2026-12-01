package br.com.videonet.auth.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declara a fila consumida pelo Auth Service com os mesmos argumentos do {@code
 * videonet-database-infra} (a declaração é idempotente), para o serviço subir mesmo sem a
 * inicialização da infra.
 */
@Configuration
public class RabbitConfig {

  @Bean
  MessageConverter conversorJson(ObjectMapper objectMapper) {
    Jackson2JsonMessageConverter conversor = new Jackson2JsonMessageConverter(objectMapper);
    // O __TypeId__ do produtor aponta para classes de outro serviço: vale o tipo do listener.
    conversor.setAlwaysConvertToInferredType(true);
    return conversor;
  }

  @Bean
  Declarables topologiaNotificacao(
      @Value("${videonet.mensageria.exchange-notificacoes}") String exchange,
      @Value("${videonet.mensageria.exchange-dlx}") String dlx,
      @Value("${videonet.mensageria.fila-notificacao}") String fila) {
    String filaDlq = fila + ".dlq";
    DirectExchange notificacoes = new DirectExchange(exchange, true, false);
    DirectExchange deadLetter = new DirectExchange(dlx, true, false);
    Queue principal =
        new Queue(
            fila,
            true,
            false,
            false,
            Map.of(
                "x-queue-type", "classic",
                "x-dead-letter-exchange", dlx,
                "x-dead-letter-routing-key", filaDlq));
    Queue dlq = new Queue(filaDlq, true, false, false, Map.of("x-queue-type", "classic"));
    Binding ligacao = BindingBuilder.bind(principal).to(notificacoes).with(fila);
    Binding ligacaoDlq = BindingBuilder.bind(dlq).to(deadLetter).with(filaDlq);
    return new Declarables(notificacoes, deadLetter, principal, dlq, ligacao, ligacaoDlq);
  }
}
