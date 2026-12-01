package br.com.videonet.auth.adapter.persistencia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ConfirmacaoEmailJpaRepository extends JpaRepository<ConfirmacaoEmailEntity, UUID> {

  Optional<ConfirmacaoEmailEntity> findByTokenHash(String tokenHash);

  @Modifying
  @Query("delete from ConfirmacaoEmailEntity c where c.usuarioId = :usuarioId")
  int remover(@Param("usuarioId") UUID usuarioId);
}
