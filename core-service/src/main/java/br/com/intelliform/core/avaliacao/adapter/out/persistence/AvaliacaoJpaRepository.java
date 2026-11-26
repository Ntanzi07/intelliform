package br.com.intelliform.core.avaliacao.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface AvaliacaoJpaRepository extends JpaRepository<AvaliacaoEntity, UUID> {

    List<AvaliacaoEntity> findTop20ByColaboradorIdOrderByCriadaEmDesc(UUID colaboradorId);
}
