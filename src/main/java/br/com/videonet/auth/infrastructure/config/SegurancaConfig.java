package br.com.videonet.auth.infrastructure.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SegurancaConfig {

  @Bean
  SecurityFilterChain segurancaHttp(HttpSecurity http) throws Exception {
    // API stateless sem cookies: o token vai no header Authorization, então não há CSRF a proteger.
    return http.csrf(AbstractHttpConfigurer::disable) // NOSONAR
        .httpBasic(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .cors(Customizer.withDefaults())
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

  /**
   * Libera o cadastro e o login para as páginas em {@code AUTH_CORS_ORIGENS} (a demo do Video
   * Service). Sem cookies: o token volta no corpo da resposta.
   */
  @Bean
  CorsConfigurationSource corsConfigurationSource(
      @Value("${videonet.cors.origens}") List<String> origens) {
    CorsConfiguration cors = new CorsConfiguration();
    cors.setAllowedOrigins(origens.stream().map(String::strip).filter(o -> !o.isEmpty()).toList());
    cors.setAllowedMethods(List.of("POST"));
    cors.setAllowedHeaders(List.of("Content-Type"));
    cors.setExposedHeaders(List.of("Retry-After"));
    cors.setAllowCredentials(false);
    cors.setMaxAge(3600L);
    UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
    fonte.registerCorsConfiguration("/auth/cadastro", cors);
    fonte.registerCorsConfiguration("/auth/login", cors);
    return fonte;
  }
}
