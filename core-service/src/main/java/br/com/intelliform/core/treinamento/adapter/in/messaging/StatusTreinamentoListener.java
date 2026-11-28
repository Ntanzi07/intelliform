package br.com.intelliform.core.treinamento.adapter.in.messaging;

import br.com.intelliform.core.shared.domain.RecursoNaoEncontradoException;
import br.com.intelliform.core.treinamento.adapter.out.messaging.RabbitConfig;
import br.com.intelliform.core.treinamento.application.port.in.AtualizarStatusTreinamentoUseCase;
import br.com.intelliform.core.treinamento.domain.MetricasModelo;
import br.com.intelliform.core.treinamento.domain.StatusTreinamento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Adapter de entrada assíncrono: recebe os eventos de andamento publicados pelo ml-worker (RF05). */
@Component
class StatusTreinamentoListener {

    private static final Logger log = LoggerFactory.getLogger(StatusTreinamentoListener.class);

    private final AtualizarStatusTreinamentoUseCase atualizar;

    StatusTreinamentoListener(AtualizarStatusTreinamentoUseCase atualizar) {
        this.atualizar = atualizar;
    }

    @RabbitListener(queues = RabbitConfig.FILA_STATUS)
    void receber(StatusMensagem mensagem) {
        if (mensagem.solicitacaoId() == null || mensagem.status() == null) {
            throw new AmqpRejectAndDontRequeueException("Mensagem de status inválida: " + mensagem);
        }
        MetricasModelo metricas = mensagem.modeloVersao() == null ? null
                : new MetricasModelo(mensagem.modeloVersao(), mensagem.acuracia(), mensagem.f1Macro());
        try {
            atualizar.atualizar(mensagem.solicitacaoId(), mensagem.status(), mensagem.progresso(),
                    mensagem.mensagem(), metricas);
        } catch (RecursoNaoEncontradoException e) {
            log.warn("Status recebido para solicitação desconhecida {}", mensagem.solicitacaoId());
            throw new AmqpRejectAndDontRequeueException(e.getMessage(), e);
        }
    }

    /** Contrato da mensagem (JSON) publicada pelo ml-worker. */
    record StatusMensagem(UUID solicitacaoId, StatusTreinamento status, int progresso, String mensagem,
                          String modeloVersao, Double acuracia, Double f1Macro) {
    }
}
