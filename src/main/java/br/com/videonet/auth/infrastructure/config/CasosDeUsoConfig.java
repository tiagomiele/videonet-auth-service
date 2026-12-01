package br.com.videonet.auth.infrastructure.config;

import br.com.videonet.auth.adapter.email.SmtpEnviadorEmail;
import br.com.videonet.auth.adapter.seguranca.BCryptCodificadorSenha;
import br.com.videonet.auth.adapter.seguranca.LimitadorTentativasRedis;
import br.com.videonet.auth.usecase.notificacao.EnviadorEmail;
import br.com.videonet.auth.usecase.notificacao.NotificarErroProcessamento;
import br.com.videonet.auth.usecase.notificacao.RegistroMensagensProcessadas;
import br.com.videonet.auth.usecase.usuario.AutenticarUsuario;
import br.com.videonet.auth.usecase.usuario.CadastrarUsuario;
import br.com.videonet.auth.usecase.usuario.CodificadorSenha;
import br.com.videonet.auth.usecase.usuario.ConfirmacoesEmail;
import br.com.videonet.auth.usecase.usuario.ConfirmarEmail;
import br.com.videonet.auth.usecase.usuario.EmissorToken;
import br.com.videonet.auth.usecase.usuario.LimitadorTentativas;
import br.com.videonet.auth.usecase.usuario.UsuarioRepositorio;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;

/** Composition root: liga os casos de uso às implementações dos adaptadores. */
@Configuration
public class CasosDeUsoConfig {

  @Bean
  Clock relogio() {
    return Clock.systemUTC();
  }

  @Bean
  CodificadorSenha codificadorSenha(@Value("${videonet.senha.custo-bcrypt}") int custo) {
    return new BCryptCodificadorSenha(custo);
  }

  @Bean
  EnviadorEmail enviadorEmail(
      JavaMailSender mailSender, @Value("${videonet.email.remetente}") String remetente) {
    return new SmtpEnviadorEmail(mailSender, remetente);
  }

  @Bean
  CadastrarUsuario cadastrarUsuario(
      UsuarioRepositorio repositorio,
      ConfirmacoesEmail confirmacoes,
      CodificadorSenha codificador,
      EnviadorEmail enviador,
      Clock relogio,
      @Value("${videonet.confirmacao.url-base}") String urlBase,
      @Value("${videonet.confirmacao.validade}") Duration validade,
      @Value("${videonet.email.fuso-horario}") ZoneId fusoHorario) {
    return new CadastrarUsuario(
        repositorio,
        confirmacoes,
        codificador,
        enviador,
        relogio,
        new CadastrarUsuario.Configuracao(urlBase, validade, fusoHorario));
  }

  @Bean
  ConfirmarEmail confirmarEmail(
      UsuarioRepositorio repositorio, ConfirmacoesEmail confirmacoes, Clock relogio) {
    return new ConfirmarEmail(repositorio, confirmacoes, relogio);
  }

  @Bean
  LimitadorTentativas limitadorTentativas(
      StringRedisTemplate redis,
      @Value("${videonet.login.maximo-falhas-por-email}") int maximoPorEmail,
      @Value("${videonet.login.maximo-falhas-por-origem}") int maximoPorOrigem,
      @Value("${videonet.login.janela}") Duration janela) {
    return new LimitadorTentativasRedis(
        redis, new LimitadorTentativasRedis.Limites(maximoPorEmail, maximoPorOrigem, janela));
  }

  @Bean
  AutenticarUsuario autenticarUsuario(
      UsuarioRepositorio repositorio,
      CodificadorSenha codificador,
      EmissorToken emissor,
      LimitadorTentativas limitador) {
    return new AutenticarUsuario(repositorio, codificador, emissor, limitador);
  }

  @Bean
  NotificarErroProcessamento notificarErroProcessamento(
      RegistroMensagensProcessadas registro,
      EnviadorEmail enviador,
      UsuarioRepositorio usuarios,
      @Value("${videonet.email.fuso-horario}") ZoneId fusoHorario) {
    return new NotificarErroProcessamento(registro, enviador, usuarios, fusoHorario);
  }
}
