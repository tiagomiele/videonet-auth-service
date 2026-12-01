package br.com.videonet.auth.usecase.notificacao;

import br.com.videonet.auth.domain.usuario.Email;
import br.com.videonet.auth.domain.usuario.Usuario;
import br.com.videonet.auth.usecase.mensageria.Mensagem;
import br.com.videonet.auth.usecase.usuario.UsuarioRepositorio;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;

/** Envia ao usuário o e-mail de erro no processamento de um vídeo. */
public class NotificarErroProcessamento {

  private static final DateTimeFormatter FORMATO_DATA =
      DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

  private final RegistroMensagensProcessadas registro;
  private final EnviadorEmail enviador;
  private final UsuarioRepositorio usuarios;
  private final ZoneId fusoHorario;

  public NotificarErroProcessamento(
      RegistroMensagensProcessadas registro,
      EnviadorEmail enviador,
      UsuarioRepositorio usuarios,
      ZoneId fusoHorario) {
    this.registro = registro;
    this.enviador = enviador;
    this.usuarios = usuarios;
    this.fusoHorario = fusoHorario;
  }

  /**
   * @return {@code false} quando a mensagem já tinha sido tratada e foi ignorada
   */
  public boolean executar(Mensagem<NotificacaoErroPayload> mensagem) {
    if (!NotificacaoErroPayload.TIPO.equals(mensagem.tipo())) {
      throw new IllegalArgumentException("tipo de mensagem não suportado: " + mensagem.tipo());
    }
    if (registro.jaProcessada(mensagem.messageId())) {
      return false;
    }
    NotificacaoErroPayload payload = mensagem.payload();
    Email destinatario = new Email(payload.email());
    String nome = buscarNome(payload.usuarioId()).orElse(destinatario.valor());
    String arquivo = textoOuPadrao(payload.nomeArquivo(), "seu vídeo");
    String corpo =
        """
        Olá, %s.

        Não foi possível processar o arquivo "%s".

        Motivo: %s
        Quando: %s
        Identificador do vídeo: %s

        Você pode enviar o arquivo novamente pela página do VideoNet.

        Equipe VideoNet
        """
            .formatted(
                nome,
                arquivo,
                textoOuPadrao(payload.motivo(), "erro não informado"),
                FORMATO_DATA.format(mensagem.ocorridoEm().atZone(fusoHorario)),
                textoOuPadrao(payload.videoId(), "-"));
    enviador.enviar(destinatario.valor(), "VideoNet: erro ao processar \"" + arquivo + "\"", corpo);
    registro.registrar(mensagem.messageId());
    return true;
  }

  private Optional<String> buscarNome(String usuarioId) {
    if (usuarioId == null) {
      return Optional.empty();
    }
    try {
      return usuarios.buscarPorId(UUID.fromString(usuarioId)).map(Usuario::nome);
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  private static String textoOuPadrao(String valor, String padrao) {
    return valor == null || valor.isBlank() ? padrao : valor;
  }
}
