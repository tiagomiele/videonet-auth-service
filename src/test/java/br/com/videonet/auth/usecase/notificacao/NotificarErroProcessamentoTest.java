package br.com.videonet.auth.usecase.notificacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.Usuario;
import br.com.videonet.auth.usecase.mensageria.Mensagem;
import br.com.videonet.auth.usecase.usuario.FakeUsuarios;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NotificarErroProcessamentoTest {

  private final List<String[]> enviados = new ArrayList<>();
  private final Set<String> processadas = new HashSet<>();
  private FakeUsuarios usuarios;
  private NotificarErroProcessamento notificar;

  @BeforeEach
  void preparar() {
    usuarios = new FakeUsuarios();
    RegistroMensagensProcessadas registro =
        new RegistroMensagensProcessadas() {
          @Override
          public boolean jaProcessada(String messageId) {
            return processadas.contains(messageId);
          }

          @Override
          public void registrar(String messageId) {
            processadas.add(messageId);
          }
        };
    EnviadorEmail enviador =
        (para, assunto, corpo) -> enviados.add(new String[] {para, assunto, corpo});
    notificar =
        new NotificarErroProcessamento(
            registro, enviador, usuarios, ZoneId.of("America/Sao_Paulo"));
  }

  @Test
  void enviaEmailComNomeDoUsuarioEDataLocal() {
    Usuario maria =
        usuarios.salvar(Usuario.novo("Maria", new Email("maria@exemplo.com"), "h", Instant.EPOCH));
    var mensagem =
        mensagem(
            "m1",
            new NotificacaoErroPayload(
                "v1",
                maria.id().toString(),
                "Maria@Exemplo.com",
                "ferias.mp4",
                "arquivo corrompido"));

    assertThat(notificar.executar(mensagem)).isTrue();

    assertThat(enviados).hasSize(1);
    String[] email = enviados.get(0);
    assertThat(email[0]).isEqualTo("maria@exemplo.com");
    assertThat(email[1]).isEqualTo("VideoNet: erro ao processar \"ferias.mp4\"");
    assertThat(email[2])
        .contains("Olá, Maria.")
        .contains("arquivo corrompido")
        .contains("01/12/2026 09:00:00")
        .contains("v1");
    assertThat(processadas).containsExactly("m1");
  }

  @Test
  void ignoraMensagemRepetida() {
    var mensagem =
        mensagem("m1", new NotificacaoErroPayload("v1", null, "a@b.com", "x.mp4", "erro"));
    assertThat(notificar.executar(mensagem)).isTrue();
    assertThat(notificar.executar(mensagem)).isFalse();
    assertThat(enviados).hasSize(1);
  }

  @Test
  void usaValoresPadraoQuandoFaltamDados() {
    var mensagem =
        mensagem("m2", new NotificacaoErroPayload(null, "nao-e-uuid", "a@b.com", " ", null));
    notificar.executar(mensagem);
    assertThat(enviados.get(0)[2])
        .contains("Olá, a@b.com.")
        .contains("\"seu vídeo\"")
        .contains("erro não informado");
  }

  @Test
  void rejeitaTipoDesconhecido() {
    var payload = new NotificacaoErroPayload("v1", null, "a@b.com", "x", "y");
    var mensagem = new Mensagem<>("m3", "c", "outro.tipo", Instant.now(), payload);
    assertThatThrownBy(() -> notificar.executar(mensagem))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(enviados).isEmpty();
  }

  private static Mensagem<NotificacaoErroPayload> mensagem(
      String id, NotificacaoErroPayload payload) {
    return new Mensagem<>(
        id, "corr-1", NotificacaoErroPayload.TIPO, Instant.parse("2026-12-01T12:00:00Z"), payload);
  }
}
