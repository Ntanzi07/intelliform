package br.com.intelliform.core.treinamento.adapter.out.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Topologia do RabbitMQ para treinamento de modelos.
 *
 * <pre>
 *  core-service ──"solicitado"──▶ [intelliform.treinamento] ──▶ treinamento.solicitacoes ──▶ ml-worker
 *  core-service ◀── treinamento.status ◀── [intelliform.treinamento] ◀──"status"── ml-worker
 * </pre>
 *
 * <p>Filas duráveis e mensagens persistentes sobrevivem a reinício do broker e esperam o ML voltar
 * (RNF02). Mensagens com erro vão para a fila *.dlq para análise, em vez de travar a fila principal.
 */
@Configuration
@EnableScheduling
public class RabbitConfig {

    public static final String EXCHANGE = "intelliform.treinamento";
    public static final String DLX = "intelliform.treinamento.dlx";
    public static final String FILA_SOLICITACOES = "treinamento.solicitacoes";
    public static final String FILA_STATUS = "treinamento.status";
    public static final String ROTA_SOLICITADO = "solicitado";
    public static final String ROTA_STATUS = "status";

    @Bean
    DirectExchange treinamentoExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    DirectExchange treinamentoDlx() {
        return new DirectExchange(DLX, true, false);
    }

    @Bean
    Queue filaSolicitacoes() {
        return QueueBuilder.durable(FILA_SOLICITACOES)
                .deadLetterExchange(DLX).deadLetterRoutingKey(FILA_SOLICITACOES).build();
    }

    @Bean
    Queue filaStatus() {
        return QueueBuilder.durable(FILA_STATUS)
                .deadLetterExchange(DLX).deadLetterRoutingKey(FILA_STATUS).build();
    }

    @Bean
    Queue filaSolicitacoesDlq() {
        return QueueBuilder.durable(FILA_SOLICITACOES + ".dlq").build();
    }

    @Bean
    Queue filaStatusDlq() {
        return QueueBuilder.durable(FILA_STATUS + ".dlq").build();
    }

    @Bean
    Binding bindingSolicitacoes() {
        return BindingBuilder.bind(filaSolicitacoes()).to(treinamentoExchange()).with(ROTA_SOLICITADO);
    }

    @Bean
    Binding bindingStatus() {
        return BindingBuilder.bind(filaStatus()).to(treinamentoExchange()).with(ROTA_STATUS);
    }

    @Bean
    Binding bindingSolicitacoesDlq() {
        return BindingBuilder.bind(filaSolicitacoesDlq()).to(treinamentoDlx()).with(FILA_SOLICITACOES);
    }

    @Bean
    Binding bindingStatusDlq() {
        return BindingBuilder.bind(filaStatusDlq()).to(treinamentoDlx()).with(FILA_STATUS);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
