# videonet-auth-service

Cadastro de usuários, login (BCrypt + JWT RS256/JWKS) e envio das notificações de erro por e-mail. Faz parte da solução **VideoNet** (Hackathon Fase 5 - SOAT/FIAP), que evolui o processador de vídeos síncrono do projeto base para uma arquitetura de microsserviços com fila, persistência e notificação.

## Papel na solução

- Cadastro de usuários e login com senha BCrypt.
- Emissão de JWT RS256 e publicação da chave pública (JWKS).
- Consumo da fila `video.notificacao` e envio do e-mail de erro (Mailpit no ambiente local).

## Repositórios da solução

| Repositório | Papel |
|---|---|
| [videonet-auth-service](https://github.com/tiagomiele/videonet-auth-service) | Cadastro, login (JWT) e notificação de erro por e-mail |
| [videonet-video-service](https://github.com/tiagomiele/videonet-video-service) | API de vídeos, status e orquestração da Saga |
| [videonet-processor-service](https://github.com/tiagomiele/videonet-processor-service) | Extração de frames com ffmpeg e geração do ZIP |
| [videonet-database-infra](https://github.com/tiagomiele/videonet-database-infra) | PostgreSQL, Redis, RabbitMQ, MinIO e Mailpit locais |
| [videonet-kubernetes-infra](https://github.com/tiagomiele/videonet-kubernetes-infra) | Stack completa, observabilidade e manifests Kubernetes |

## Stack

Java 21, Spring Boot 3.5, Maven, Clean Architecture (4 anéis validados com ArchUnit), Actuator + Prometheus, OpenAPI (Swagger), logs JSON com `correlationId`, JaCoCo (mínimo 80%), Spotless, SonarCloud, Trivy, Gitleaks e imagem Docker publicada no GHCR.

## Estrutura

```text
src/main/java/br/com/videonet/auth
├── domain          # entidades e regras puras (sem frameworks)
├── usecase         # casos de uso, portas (gateways) e contrato das mensagens
├── adapter         # web, persistência, mensageria e integrações
└── infrastructure  # configuração do Spring
```

## API

| Método | Rota | Resposta |
|---|---|---|
| POST | `/auth/cadastro` | 201 `{id, nome, email}`; 400 dados inválidos; 409 e-mail já cadastrado |
| POST | `/auth/login` | 200 `{accessToken, tokenType: "Bearer", expiresIn}`; 401 `e-mail ou senha inválidos` |
| GET | `/.well-known/jwks.json` | Chave pública RSA (com `kid`) para validar os tokens |

- Erros no formato RFC 7807 (`application/problem+json`).
- Token JWT RS256 com `sub` (id do usuário), `email`, `nome`, `iss` e `aud`, válido por 1 hora.
- Senhas com BCrypt; o e-mail é guardado em minúsculas.

## Notificação de erro

Consome `video.notificacao` (mensagem `video.notificar.erro`, conforme o [contrato de mensagens](https://github.com/tiagomiele/videonet-video-service/blob/main/docs/arquitetura/contrato-mensagens.md)) e envia o e-mail por SMTP (Mailpit no ambiente local).

- Idempotente: o `messageId` é gravado em `auth.mensagens_processadas`, e uma mensagem repetida é ignorada.
- 3 tentativas com espera crescente; depois a mensagem vai para `video.notificacao.dlq`.
- O serviço declara a fila e a DLQ com os mesmos argumentos do `videonet-database-infra`.

## Configuração

Os valores padrão apontam para a infraestrutura local do [videonet-database-infra](https://github.com/tiagomiele/videonet-database-infra).

| Variável | Padrão | Uso |
|---|---|---|
| `SERVER_PORT` | `8080` | Porta HTTP |
| `DB_HOST` / `DB_PORTA` / `DB_NOME` | `localhost` / `5432` / `videonet` | PostgreSQL (schema `auth`, Flyway) |
| `DB_USUARIO` / `DB_SENHA` | `videonet_auth` / `local-auth-pg` | Usuário do schema `auth` |
| `RABBITMQ_HOST` / `RABBITMQ_PORTA` / `RABBITMQ_VHOST` | `localhost` / `5672` / `videonet` | RabbitMQ |
| `RABBITMQ_USUARIO` / `RABBITMQ_SENHA` | `videonet` / `local-rabbit` | Credenciais do RabbitMQ |
| `SMTP_HOST` / `SMTP_PORTA` | `localhost` / `1025` | SMTP (Mailpit) |
| `JWT_CHAVE_PRIVADA` | vazia | Chave RSA em PEM PKCS#8. Vazia: chave temporária (só para desenvolvimento; várias réplicas precisam da mesma chave) |
| `JWT_EMISSOR` / `JWT_AUDIENCIA` / `JWT_VALIDADE` | `videonet-auth-service` / `videonet` / `1h` | Claims `iss`, `aud` e validade |
| `EMAIL_REMETENTE` | `VideoNet <nao-responda@videonet.local>` | Remetente do e-mail |

Para gerar uma chave: `openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out jwt.pem`.

## Como executar (PowerShell)

Pré-requisitos: JDK 21, Docker Desktop e a infraestrutura local no ar (`.\scripts\subir.ps1` no `videonet-database-infra`).

```powershell
.\mvnw.cmd spotless:apply verify   # formata e roda os testes (Testcontainers) com cobertura
$env:SERVER_PORT = '8081'
.\mvnw.cmd spring-boot:run
```

Cadastro e login:

```powershell
$base = 'http://localhost:8081'
$usuario = @{ nome = 'Maria'; email = 'maria@exemplo.com'; senha = 'senhaForte123' } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$base/auth/cadastro" -ContentType 'application/json' -Body $usuario
$login = @{ email = 'maria@exemplo.com'; senha = 'senhaForte123' } | ConvertTo-Json
$token = (Invoke-RestMethod -Method Post -Uri "$base/auth/login" -ContentType 'application/json' -Body $login).accessToken
```

| Endpoint | Descrição |
|---|---|
| http://localhost:8081/swagger-ui.html | Documentação da API |
| http://localhost:8081/actuator/health | Health check (liveness/readiness em `/actuator/health/*`) |
| http://localhost:8081/actuator/prometheus | Métricas para o Prometheus |
| http://localhost:8025 | Caixa de entrada do Mailpit (e-mails de erro) |

## Fluxo de branches

`feature` → PR para `homolog` → PR de `homolog` para `main`. O CI roda em todo push e PR; o CD publica a imagem `ghcr.io/tiagomiele/videonet-auth-service` nas branches `homolog` e `main`.
