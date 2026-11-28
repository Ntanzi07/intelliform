package br.com.intelliform.core.treinamento.adapter.out.messaging;

import br.com.intelliform.core.treinamento.application.port.out.FilaDeTreinamento;
import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Adapter de saída: publica a solicitação no RabbitMQ e espera a confirmação (publisher confirm). */
@Component
class RabbitFilaDeTreinamento implements FilaDeTreinamento {

    private static final long ESPERA_CONFIRMACAO_SEGUNDOS = 3;

    private final RabbitTemplate rabbit;

    RabbitFilaDeTreinamento(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Override
    public boolean publicar(SolicitacaoTreinamento s) {
        var mensagem = new SolicitacaoMensagem(s.getId(), s.getDescricao(), s.getQuantidadeAmostras());
        var correlacao = new CorrelationData(s.getId().toString());
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROTA_SOLICITADO, mensagem, correlacao);
        try {
            return correlacao.getFuture().get(ESPERA_CONFIRMACAO_SEGUNDOS, TimeUnit.SECONDS).isAck();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /** Contrato da mensagem (JSON) lido pelo ml-worker. */
    record SolicitacaoMensagem(UUID solicitacaoId, String descricao, int quantidadeAmostras) {
    }
}
