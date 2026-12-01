package br.com.videonet.auth.adapter.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

interface MensagemProcessadaJpaRepository extends JpaRepository<MensagemProcessadaEntity, String> {}
