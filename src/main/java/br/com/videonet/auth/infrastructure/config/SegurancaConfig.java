package br.com.videonet.auth.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SegurancaConfig {

  @Bean
  SecurityFilterChain segurancaHttp(HttpSecurity http) throws Exception {
    // API stateless sem cookies: o token vai no header Authorization, então não há CSRF a proteger.
    return http.csrf(AbstractHttpConfigurer::disable) // NOSONAR
        .httpBasic(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            regras ->
                regras
                    .requestMatchers(HttpMethod.POST, "/auth/cadastro", "/auth/login")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/.well-known/jwks.json", "/auth/confirmacao")
                    .permitAll()
                    .requestMatchers(
                        "/error",
                        "/actuator/**",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html")
                    .permitAll()
                    .anyRequest()
                    .denyAll())
        .build();
  }
}
