package br.com.intelliform.core.treinamento.application.port.in;

import br.com.intelliform.core.treinamento.domain.MetricasModelo;
import br.com.intelliform.core.treinamento.domain.StatusTreinamento;

import java.util.UUID;

/** Port de entrada usado pelo consumidor da fila de status publicada pelo ml-worker. */
public interface AtualizarStatusTreinamentoUseCase {

    void atualizar(UUID solicitacaoId, StatusTreinamento status, int progresso, String mensagem,
                   MetricasModelo metricas);
}
