package br.com.intelliform.core.treinamento.adapter.out.persistence;

import br.com.intelliform.core.treinamento.domain.EventoTreinamento;
import br.com.intelliform.core.treinamento.domain.MetricasModelo;
import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;
import br.com.intelliform.core.treinamento.domain.StatusTreinamento;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "treinamento_solicitacao")
class SolicitacaoEntity {

    @Id
    private UUID id;
    private String descricao;
    @Column(name = "quantidade_amostras")
    private int quantidadeAmostras;
    @Column(name = "solicitado_por")
    private String solicitadoPor;
    @Enumerated(EnumType.STRING)
    private StatusTreinamento status;
    private int progresso;
    private String mensagem;
    @Column(name = "modelo_versao")
    private String modeloVersao;
    private BigDecimal acuracia;
    @Column(name = "f1_macro")
    private BigDecimal f1Macro;
    /** Só muda pela query pontual marcarEnviada; um save normal nunca sobrescreve esta coluna. */
    @Column(name = "enviada_fila_em", updatable = false)
    private Instant enviadaFilaEm;
    @Column(name = "criada_em")
    private Instant criadaEm;
    @Column(name = "atualizada_em")
    private Instant atualizadaEm;

    @OneToMany(mappedBy = "solicitacao", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("ocorridoEm ASC")
    @BatchSize(size = 50)
    private List<EventoEntity> eventos = new ArrayList<>();

    protected SolicitacaoEntity() {
    }

    static SolicitacaoEntity de(SolicitacaoTreinamento s) {
        SolicitacaoEntity e = new SolicitacaoEntity();
        e.id = s.getId();
        e.descricao = s.getDescricao();
        e.quantidadeAmostras = s.getQuantidadeAmostras();
        e.solicitadoPor = s.getSolicitadoPor();
        e.status = s.getStatus();
        e.progresso = s.getProgresso();
        e.mensagem = s.getMensagem();
        MetricasModelo m = s.getMetricas();
        if (m != null) {
            e.modeloVersao = m.modeloVersao();
            e.acuracia = m.acuracia() == null ? null : BigDecimal.valueOf(m.acuracia());
            e.f1Macro = m.f1Macro() == null ? null : BigDecimal.valueOf(m.f1Macro());
        }
        e.enviadaFilaEm = s.getEnviadaFilaEm();
        e.criadaEm = s.getCriadaEm();
        e.atualizadaEm = s.getAtualizadaEm();
        s.getEventos().forEach(ev -> e.eventos.add(EventoEntity.de(ev, e)));
        return e;
    }

    SolicitacaoTreinamento paraDominio() {
        MetricasModelo metricas = modeloVersao == null ? null : new MetricasModelo(modeloVersao,
                acuracia == null ? null : acuracia.doubleValue(), f1Macro == null ? null : f1Macro.doubleValue());
        List<EventoTreinamento> lista = eventos.stream().map(EventoEntity::paraDominio).toList();
        return SolicitacaoTreinamento.restaurar(id, descricao, quantidadeAmostras, solicitadoPor, status, progresso,
                mensagem, metricas, enviadaFilaEm, criadaEm, atualizadaEm, lista);
    }
}
