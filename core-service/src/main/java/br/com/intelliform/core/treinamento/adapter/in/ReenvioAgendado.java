package br.com.intelliform.core.treinamento.adapter.in;

import br.com.intelliform.core.treinamento.application.service.TreinamentoService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Adapter de entrada por tempo: aciona o reenvio de solicitações que não chegaram à fila (outbox). */
@Component
class ReenvioAgendado {

    private final TreinamentoService service;

    ReenvioAgendado(TreinamentoService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${intelliform.treinamento.reenvio-intervalo-ms}",
            initialDelayString = "${intelliform.treinamento.reenvio-intervalo-ms}")
    void reenviar() {
        service.reenviarPendentes();
    }
}
