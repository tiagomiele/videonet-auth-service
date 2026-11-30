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

## Como executar (PowerShell)

Pré-requisitos: JDK 21 e Docker Desktop.

```powershell
.\mvnw.cmd spotless:apply verify   # formata, testa e valida a cobertura
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Ou com Docker:

```powershell
docker build -t videonet-auth-service .
docker run --rm -p 127.0.0.1:8080:8080 videonet-auth-service
```

| Endpoint | Descrição |
|---|---|
| http://localhost:8080/swagger-ui.html | Documentação da API |
| http://localhost:8080/actuator/health | Health check (liveness/readiness em `/actuator/health/*`) |
| http://localhost:8080/actuator/prometheus | Métricas para o Prometheus |

## Fluxo de branches

`feature` → PR para `homolog` → PR de `homolog` para `main`. O CI roda em todo push e PR; o CD publica a imagem `ghcr.io/tiagomiele/videonet-auth-service` nas branches `homolog` e `main`.
