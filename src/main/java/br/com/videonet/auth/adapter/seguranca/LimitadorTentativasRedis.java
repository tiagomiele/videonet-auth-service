package br.com.videonet.auth.adapter.seguranca;

import br.com.videonet.auth.usecase.usuario.LimitadorTentativas;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/**
 * Janela fixa no Redis, compartilhada entre as réplicas: cada falha incrementa um contador que
 * expira junto com a janela.
 */
public class LimitadorTentativasRedis implements LimitadorTentativas {

  private static final String PREFIXO_EMAIL = "videonet:auth:login:email:";
  private static final String PREFIXO_ORIGEM = "videonet:auth:login:origem:";
  // INCR + PEXPIRE atômicos: o contador nunca fica sem prazo.
  private static final RedisScript<Long> INCREMENTAR =
      RedisScript.of(
          "local n = redis.call('INCR', KEYS[1]) "
              + "if n == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]) end "
              + "return n",
          Long.class);

  private final StringRedisTemplate redis;
  private final Limites limites;

  public LimitadorTentativasRedis(StringRedisTemplate redis, Limites limites) {
    this.redis = redis;
    this.limites = limites;
  }

  @Override
  public Optional<Duration> tempoBloqueado(String email, String origem) {
    Optional<Duration> porEmail = bloqueio(PREFIXO_EMAIL + email, limites.maximoPorEmail());
    if (porEmail.isPresent() || origem == null) {
      return porEmail;
    }
    return bloqueio(PREFIXO_ORIGEM + origem, limites.maximoPorOrigem());
  }

  @Override
  public void registrarFalha(String email, String origem) {
    incrementar(PREFIXO_EMAIL + email);
    if (origem != null) {
      incrementar(PREFIXO_ORIGEM + origem);
    }
  }

  @Override
  public void limpar(String email) {
    redis.delete(PREFIXO_EMAIL + email);
  }

  private Optional<Duration> bloqueio(String chave, int maximo) {
    String valor = redis.opsForValue().get(chave);
    if (valor == null || Long.parseLong(valor) < maximo) {
      return Optional.empty();
    }
    Long segundos = redis.getExpire(chave, TimeUnit.SECONDS);
    return Optional.of(Duration.ofSeconds(segundos == null ? 1 : Math.max(segundos, 1)));
  }

  private void incrementar(String chave) {
    redis.execute(INCREMENTAR, List.of(chave), String.valueOf(limites.janela().toMillis()));
  }

  public record Limites(int maximoPorEmail, int maximoPorOrigem, Duration janela) {}
}
