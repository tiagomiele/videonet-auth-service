package br.com.videonet.auth.adapter.web;

import br.com.videonet.auth.adapter.web.dto.CadastroRequest;
import br.com.videonet.auth.adapter.web.dto.LoginRequest;
import br.com.videonet.auth.adapter.web.dto.TokenResponse;
import br.com.videonet.auth.adapter.web.dto.UsuarioResponse;
import br.com.videonet.auth.usecase.usuario.AutenticarUsuario;
import br.com.videonet.auth.usecase.usuario.CadastrarUsuario;
import br.com.videonet.auth.usecase.usuario.ConfirmarEmail;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação")
@RestController
@RequestMapping("/auth")
public class AuthController {

  private static final String PAGINA_CONFIRMADO =
      """
      <!DOCTYPE html>
      <html lang="pt-BR"><head><meta charset="utf-8"><title>VideoNet</title></head>
      <body><h1>E-mail confirmado</h1><p>Você já pode entrar no VideoNet.</p></body></html>
      """;

  private final CadastrarUsuario cadastrar;
  private final AutenticarUsuario autenticar;
  private final ConfirmarEmail confirmar;

  public AuthController(
      CadastrarUsuario cadastrar, AutenticarUsuario autenticar, ConfirmarEmail confirmar) {
    this.cadastrar = cadastrar;
    this.autenticar = autenticar;
    this.confirmar = confirmar;
  }

  @Operation(summary = "Cadastra um usuário e envia o link de confirmação por e-mail")
  @ApiResponse(responseCode = "201", description = "Usuário criado, aguardando confirmação")
  @ApiResponse(responseCode = "400", description = "Dados inválidos")
  @ApiResponse(responseCode = "409", description = "E-mail já cadastrado")
  @ApiResponse(responseCode = "503", description = "E-mail de confirmação não pôde ser enviado")
  @PostMapping("/cadastro")
  @ResponseStatus(HttpStatus.CREATED)
  public UsuarioResponse cadastrar(@Valid @RequestBody CadastroRequest requisicao) {
    return UsuarioResponse.de(
        cadastrar.executar(
            new CadastrarUsuario.Comando(
                requisicao.nome(), requisicao.email(), requisicao.senha())));
  }

  @Operation(summary = "Confirma o e-mail pelo link enviado no cadastro")
  @ApiResponse(responseCode = "200", description = "E-mail confirmado")
  @ApiResponse(responseCode = "400", description = "Link inválido ou expirado")
  // Sem "produces": o erro (link inválido) sai como ProblemDetail em JSON.
  @GetMapping("/confirmacao")
  public ResponseEntity<String> confirmar(@RequestParam String token) {
    confirmar.executar(token);
    return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(PAGINA_CONFIRMADO);
  }

  @Operation(summary = "Autentica e devolve um JWT RS256")
  @ApiResponse(responseCode = "200", description = "Token emitido")
  @ApiResponse(responseCode = "401", description = "E-mail ou senha inválidos")
  @ApiResponse(responseCode = "403", description = "E-mail ainda não confirmado")
  @ApiResponse(responseCode = "429", description = "Muitas tentativas; veja o Retry-After")
  @PostMapping("/login")
  public TokenResponse login(@Valid @RequestBody LoginRequest requisicao, HttpServletRequest http) {
    return TokenResponse.de(
        autenticar.executar(requisicao.email(), requisicao.senha(), http.getRemoteAddr()));
  }
}
