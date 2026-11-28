package br.com.intelliform.core.treinamento.adapter.out.persistence;

import br.com.intelliform.core.treinamento.application.port.out.TreinamentoRepository;
import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class TreinamentoPersistenceAdapter implements TreinamentoRepository {

    private final SolicitacaoJpaRepository jpa;

    TreinamentoPersistenceAdapter(SolicitacaoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public SolicitacaoTreinamento salvar(SolicitacaoTreinamento solicitacao) {
        return jpa.save(SolicitacaoEntity.de(solicitacao)).paraDominio();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitacaoTreinamento> buscarPorId(UUID id) {
        return jpa.findById(id).map(SolicitacaoEntity::paraDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoTreinamento> listarRecentes(int limite) {
        var pagina = PageRequest.of(0, limite, Sort.by(Sort.Direction.DESC, "criadaEm"));
        return jpa.findAll(pagina).map(SolicitacaoEntity::paraDominio).getContent();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoTreinamento> listarNaoEnviadas(Instant criadasAntesDe, int limite) {
        return jpa.findByEnviadaFilaEmIsNullAndCriadaEmBeforeOrderByCriadaEmAsc(criadasAntesDe, PageRequest.of(0, limite)).stream()
                .map(SolicitacaoEntity::paraDominio).toList();
    }

    @Override
    public void marcarEnviada(UUID id) {
        jpa.marcarEnviada(id, Instant.now());
    }
}
