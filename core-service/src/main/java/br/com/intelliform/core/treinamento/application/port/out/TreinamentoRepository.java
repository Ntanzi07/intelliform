package br.com.intelliform.core.treinamento.application.port.out;

import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TreinamentoRepository {

    SolicitacaoTreinamento salvar(SolicitacaoTreinamento solicitacao);

    Optional<SolicitacaoTreinamento> buscarPorId(UUID id);

    List<SolicitacaoTreinamento> listarRecentes(int limite);

    /**
     * Solicitações aceitas que ainda não chegaram ao RabbitMQ (ex.: o broker estava fora),
     * criadas antes do instante informado.
     */
    List<SolicitacaoTreinamento> listarNaoEnviadas(Instant criadasAntesDe, int limite);

    /**
     * Marca só a coluna "enviada para a fila". É uma atualização pontual de propósito: o worker
     * pode já ter publicado EM_ANDAMENTO, e salvar a entidade inteira sobrescreveria esse status.
     */
    void marcarEnviada(UUID id);
}
