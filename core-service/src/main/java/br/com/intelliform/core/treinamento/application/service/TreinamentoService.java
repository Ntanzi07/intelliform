package br.com.intelliform.core.treinamento.application.service;

import br.com.intelliform.core.shared.domain.RecursoNaoEncontradoException;
import br.com.intelliform.core.treinamento.application.port.in.AcompanharTreinamentoUseCase;
import br.com.intelliform.core.treinamento.application.port.in.AtualizarStatusTreinamentoUseCase;
import br.com.intelliform.core.treinamento.application.port.in.SolicitarTreinamentoUseCase;
import br.com.intelliform.core.treinamento.application.port.out.FilaDeTreinamento;
import br.com.intelliform.core.treinamento.application.port.out.TreinamentoRepository;
import br.com.intelliform.core.treinamento.domain.MetricasModelo;
import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;
import br.com.intelliform.core.treinamento.domain.StatusTreinamento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * RF05 + RNF02.
 *
 * <p>Como a solicitação nunca se perde:
 * <ol>
 *   <li>É gravada no banco como PENDENTE (commit imediato) e o usuário recebe 202 na hora.</li>
 *   <li>Em seguida é publicada na fila durável do RabbitMQ. Se o serviço de ML estiver fora,
 *       ela espera na fila; quando ele voltar, processa.</li>
 *   <li>Se nem o RabbitMQ estiver disponível, ela continua no banco marcada como "não enviada"
 *       e {@link #reenviarPendentes()} tenta de novo periodicamente (padrão outbox).</li>
 * </ol>
 */
@Service
public class TreinamentoService implements SolicitarTreinamentoUseCase, AcompanharTreinamentoUseCase,
        AtualizarStatusTreinamentoUseCase {

    private static final Logger log = LoggerFactory.getLogger(TreinamentoService.class);
    private static final int LIMITE_LISTAGEM = 50;
    private static final int LOTE_REENVIO = 20;
    /**
     * Só reenvia o que está "parado" há algum tempo. Sem essa carência, o agendador poderia pegar
     * uma solicitação recém-gravada no intervalo entre o save e a confirmação do broker e
     * publicá-la duas vezes (aconteceu nos testes ponta a ponta).
     */
    static final Duration CARENCIA_REENVIO = Duration.ofSeconds(10);

    private final TreinamentoRepository repository;
    private final FilaDeTreinamento fila;

    public TreinamentoService(TreinamentoRepository repository, FilaDeTreinamento fila) {
        this.repository = repository;
        this.fila = fila;
    }

    /** Sem @Transactional: o registro precisa estar gravado ANTES de ir para a fila. */
    @Override
    public SolicitacaoTreinamento solicitar(String descricao, int quantidadeAmostras, String solicitadoPor) {
        SolicitacaoTreinamento solicitacao = repository.salvar(
                SolicitacaoTreinamento.nova(descricao, quantidadeAmostras, solicitadoPor));
        if (enviarParaFila(solicitacao)) {
            solicitacao.marcarEnviadaParaFila();
        }
        return solicitacao;
    }

    /** Chamado pelo agendador: reenvia o que ficou no banco sem chegar ao broker. */
    public int reenviarPendentes() {
        int enviadas = 0;
        for (SolicitacaoTreinamento solicitacao : repository.listarNaoEnviadas(Instant.now().minus(CARENCIA_REENVIO), LOTE_REENVIO)) {
            if (enviarParaFila(solicitacao)) {
                enviadas++;
            }
        }
        if (enviadas > 0) {
            log.info("{} solicitação(ões) de treinamento reenviada(s) para a fila", enviadas);
        }
        return enviadas;
    }

    private boolean enviarParaFila(SolicitacaoTreinamento solicitacao) {
        boolean confirmada;
        try {
            confirmada = fila.publicar(solicitacao);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ indisponível; solicitação {} fica guardada para reenvio ({})",
                    solicitacao.getId(), e.getMessage());
            confirmada = false;
        }
        if (confirmada) {
            repository.marcarEnviada(solicitacao.getId());
        }
        return confirmada;
    }

    @Override
    @Transactional
    public void atualizar(UUID solicitacaoId, StatusTreinamento status, int progresso, String mensagem,
                          MetricasModelo metricas) {
        SolicitacaoTreinamento solicitacao = buscar(solicitacaoId);
        if (solicitacao.aplicar(status, progresso, mensagem, metricas)) {
            repository.salvar(solicitacao);
        } else {
            log.debug("Evento ignorado para {}: {} {}% (estado atual {} {}%)", solicitacaoId, status, progresso,
                    solicitacao.getStatus(), solicitacao.getProgresso());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoTreinamento> listarRecentes() {
        return repository.listarRecentes(LIMITE_LISTAGEM);
    }

    @Override
    @Transactional(readOnly = true)
    public SolicitacaoTreinamento buscar(UUID id) {
        return repository.buscarPorId(id).orElseThrow(() -> new RecursoNaoEncontradoException("Treinamento", id));
    }
}
