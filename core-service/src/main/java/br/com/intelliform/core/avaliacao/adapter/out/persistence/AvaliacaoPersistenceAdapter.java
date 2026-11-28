package br.com.intelliform.core.avaliacao.adapter.out.persistence;

import br.com.intelliform.core.avaliacao.application.port.out.AvaliacaoRepository;
import br.com.intelliform.core.avaliacao.domain.Avaliacao;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
class AvaliacaoPersistenceAdapter implements AvaliacaoRepository {

    private final AvaliacaoJpaRepository jpa;

    AvaliacaoPersistenceAdapter(AvaliacaoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Avaliacao salvar(Avaliacao avaliacao) {
        return jpa.save(AvaliacaoEntity.de(avaliacao)).paraDominio();
    }

    @Override
    public List<Avaliacao> listarPorColaborador(UUID colaboradorId) {
        return jpa.findTop20ByColaboradorIdOrderByCriadaEmDesc(colaboradorId).stream()
                .map(AvaliacaoEntity::paraDominio).toList();
    }
}
