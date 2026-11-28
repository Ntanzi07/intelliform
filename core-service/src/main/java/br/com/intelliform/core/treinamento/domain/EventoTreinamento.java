package br.com.intelliform.core.treinamento.domain;

import java.time.Instant;
import java.util.UUID;

/** Um passo do andamento, mostrado na linha do tempo da solicitação. */
public record EventoTreinamento(UUID id, StatusTreinamento status, int progresso, String mensagem, Instant ocorridoEm) {

    public static EventoTreinamento de(StatusTreinamento status, int progresso, String mensagem) {
        return new EventoTreinamento(UUID.randomUUID(), status, progresso, mensagem, Instant.now());
    }
}
