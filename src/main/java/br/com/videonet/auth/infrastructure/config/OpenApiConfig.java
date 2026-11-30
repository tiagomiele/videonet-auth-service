package br.com.videonet.auth.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  OpenAPI openApi(@Value("${spring.application.name}") String nome) {
    return new OpenAPI()
        .info(
            new Info()
                .title("VideoNet Auth Service")
                .description(
                    "Cadastro de usuários, login (BCrypt + JWT RS256/JWKS) e envio das notificações"
                        + " de erro por e-mail.")
                .version("0.1.0")
                .summary(nome));
  }
}
