package br.com.intelliform.core.treinamento.adapter.out.persistence;

import br.com.intelliform.core.treinamento.domain.EventoTreinamento;
import br.com.intelliform.core.treinamento.domain.StatusTreinamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "treinamento_evento")
class EventoEntity {

    @Id
    private UUID id;
    @ManyToOne
    @JoinColumn(name = "solicitacao_id")
    private SolicitacaoEntity solicitacao;
    @Enumerated(EnumType.STRING)
    private StatusTreinamento status;
    private int progresso;
    private String mensagem;
    @Column(name = "ocorrido_em")
    private Instant ocorridoEm;

    protected EventoEntity() {
    }

    static EventoEntity de(EventoTreinamento ev, SolicitacaoEntity solicitacao) {
        EventoEntity e = new EventoEntity();
        e.id = ev.id();
        e.solicitacao = solicitacao;
        e.status = ev.status();
        e.progresso = ev.progresso();
        e.mensagem = ev.mensagem();
        e.ocorridoEm = ev.ocorridoEm();
        return e;
    }

    EventoTreinamento paraDominio() {
        return new EventoTreinamento(id, status, progresso, mensagem, ocorridoEm);
    }
}
