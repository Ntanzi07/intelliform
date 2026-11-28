package br.com.intelliform.core.treinamento.application.port.out;

import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;

/** Port de saída: entrega a solicitação para processamento assíncrono. Hoje é o RabbitMQ. */
public interface FilaDeTreinamento {

    /** @return true se o broker confirmou o recebimento */
    boolean publicar(SolicitacaoTreinamento solicitacao);
}
