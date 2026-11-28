package br.com.intelliform.core.treinamento.adapter.out.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

interface SolicitacaoJpaRepository extends JpaRepository<SolicitacaoEntity, UUID> {

    List<SolicitacaoEntity> findByEnviadaFilaEmIsNullAndCriadaEmBeforeOrderByCriadaEmAsc(Instant limite, Pageable pageable);

    @Modifying
    @Transactional
    @Query("update SolicitacaoEntity s set s.enviadaFilaEm = :agora where s.id = :id and s.enviadaFilaEm is null")
    int marcarEnviada(@Param("id") UUID id, @Param("agora") Instant agora);
}
