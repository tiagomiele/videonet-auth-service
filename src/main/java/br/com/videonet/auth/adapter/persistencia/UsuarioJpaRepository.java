package br.com.videonet.auth.adapter.persistencia;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface UsuarioJpaRepository extends JpaRepository<UsuarioEntity, UUID> {

  Optional<UsuarioEntity> findByEmail(String email);

  @Modifying
  @Query("update UsuarioEntity u set u.emailConfirmadoEm = :em where u.id = :id")
  int marcarEmailConfirmado(@Param("id") UUID id, @Param("em") Instant em);

  // A confirmação pendente sai junto pelo ON DELETE CASCADE.
  @Modifying
  @Query("delete from UsuarioEntity u where u.id = :id and u.emailConfirmadoEm is null")
  int removerPendente(@Param("id") UUID id);
}
