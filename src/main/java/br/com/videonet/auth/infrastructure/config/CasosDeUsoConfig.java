package br.com.videonet.auth.infrastructure.config;

import br.com.videonet.auth.adapter.email.SmtpEnviadorEmail;
import br.com.videonet.auth.adapter.seguranca.BCryptCodificadorSenha;
import br.com.videonet.auth.usecase.notificacao.EnviadorEmail;
import br.com.videonet.auth.usecase.notificacao.NotificarErroProcessamento;
import br.com.videonet.auth.usecase.notificacao.RegistroMensagensProcessadas;
import br.com.videonet.auth.usecase.usuario.AutenticarUsuario;
import br.com.videonet.auth.usecase.usuario.CadastrarUsuario;
import br.com.videonet.auth.usecase.usuario.CodificadorSenha;
import br.com.videonet.auth.usecase.usuario.EmissorToken;
import br.com.videonet.auth.usecase.usuario.UsuarioRepositorio;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
      UsuarioRepositorio repositorio, CodificadorSenha codificador, Clock relogio) {
    return new CadastrarUsuario(repositorio, codificador, relogio);
  }

  @Bean
  AutenticarUsuario autenticarUsuario(
      UsuarioRepositorio repositorio, CodificadorSenha codificador, EmissorToken emissor) {
    return new AutenticarUsuario(repositorio, codificador, emissor);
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
