package br.com.videonet.auth.adapter.web;

import br.com.videonet.auth.adapter.web.dto.CadastroRequest;
import br.com.videonet.auth.adapter.web.dto.LoginRequest;
import br.com.videonet.auth.adapter.web.dto.TokenResponse;
import br.com.videonet.auth.adapter.web.dto.UsuarioResponse;
import br.com.videonet.auth.usecase.usuario.AutenticarUsuario;
import br.com.videonet.auth.usecase.usuario.CadastrarUsuario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação")
@RestController
@RequestMapping("/auth")
public class AuthController {

  private final CadastrarUsuario cadastrar;
  private final AutenticarUsuario autenticar;

  public AuthController(CadastrarUsuario cadastrar, AutenticarUsuario autenticar) {
    this.cadastrar = cadastrar;
    this.autenticar = autenticar;
  }

  @Operation(summary = "Cadastra um usuário")
  @ApiResponse(responseCode = "201", description = "Usuário criado")
  @ApiResponse(responseCode = "400", description = "Dados inválidos")
  @ApiResponse(responseCode = "409", description = "E-mail já cadastrado")
  @PostMapping("/cadastro")
  @ResponseStatus(HttpStatus.CREATED)
  public UsuarioResponse cadastrar(@Valid @RequestBody CadastroRequest requisicao) {
    return UsuarioResponse.de(
        cadastrar.executar(
            new CadastrarUsuario.Comando(
                requisicao.nome(), requisicao.email(), requisicao.senha())));
  }

  @Operation(summary = "Autentica e devolve um JWT RS256")
  @ApiResponse(responseCode = "200", description = "Token emitido")
  @ApiResponse(responseCode = "401", description = "E-mail ou senha inválidos")
  @PostMapping("/login")
  public TokenResponse login(@Valid @RequestBody LoginRequest requisicao) {
    return TokenResponse.de(autenticar.executar(requisicao.email(), requisicao.senha()));
  }
}
