package br.com.intelliform.agent.adapter.out.persistence;

import br.com.intelliform.agent.adapter.out.persistence.Entidades.AcompanhamentoEntity;
import br.com.intelliform.agent.adapter.out.persistence.Entidades.AuditoriaEntity;
import br.com.intelliform.agent.adapter.out.persistence.Entidades.PropostaEntity;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface PropostaJpa extends JpaRepository<PropostaEntity, UUID> {
    List<PropostaEntity> findByStatus(PropostaDeAcao.Status status, PageRequest pagina);
}
