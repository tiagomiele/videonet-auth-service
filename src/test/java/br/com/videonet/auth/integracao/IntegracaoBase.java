package br.com.videonet.auth.integracao;

import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.containers.wait.strategy.Wait;

/** Contexto Spring com PostgreSQL, RabbitMQ e Mailpit reais (Testcontainers), compartilhado. */
@AutoConfigureObservability
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(IntegracaoBase.Containers.class)
@TestPropertySource(
    properties = {
      "spring.flyway.create-schemas=true",
      "spring.rabbitmq.listener.simple.retry.initial-interval=100ms",
      "spring.rabbitmq.listener.simple.retry.max-interval=200ms",
      "videonet.senha.custo-bcrypt=4",
      "videonet.login.maximo-falhas-por-origem=1000"
    })
public abstract class IntegracaoBase {

  @TestConfiguration(proxyBeanMethods = false)
  static class Containers {

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgres() {
      return new PostgreSQLContainer<>("postgres:16.16-alpine");
    }

    @Bean
    @ServiceConnection
    RabbitMQContainer rabbit() {
      return new RabbitMQContainer("rabbitmq:3.13-management-alpine");
    }

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
      return new GenericContainer<>("redis:7.4.12-alpine").withExposedPorts(6379);
    }

    @Bean
    GenericContainer<?> mailpit() {
      return new GenericContainer<>("axllent/mailpit:v1.34.1")
          .withExposedPorts(1025, 8025)
          .waitingFor(Wait.forHttp("/readyz").forPort(8025));
    }

    @Bean
    DynamicPropertyRegistrar propriedadesMailpit(GenericContainer<?> mailpit) {
      return registro -> {
        registro.add("spring.mail.host", mailpit::getHost);
        registro.add("spring.mail.port", () -> mailpit.getMappedPort(1025));
        registro.add(
            "teste.mailpit.api",
            () -> "http://" + mailpit.getHost() + ":" + mailpit.getMappedPort(8025) + "/api/v1");
      };
    }
  }
}
