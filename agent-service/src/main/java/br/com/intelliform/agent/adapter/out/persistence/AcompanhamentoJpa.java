package br.com.intelliform.agent.adapter.out.persistence;

import br.com.intelliform.agent.adapter.out.persistence.Entidades.AcompanhamentoEntity;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface AcompanhamentoJpa extends JpaRepository<AcompanhamentoEntity, UUID> {
    List<AcompanhamentoEntity> findByColaboradorNomeContainingIgnoreCase(String nome, PageRequest pagina);
}
