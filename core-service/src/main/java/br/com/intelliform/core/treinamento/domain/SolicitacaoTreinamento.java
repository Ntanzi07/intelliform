package br.com.intelliform.core.treinamento.domain;

import br.com.intelliform.core.shared.domain.DadosInvalidosException;
import br.com.intelliform.core.shared.domain.Validacao;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Solicitação de treinamento de um novo modelo de ML (RF05).
 *
 * <p>Nasce PENDENTE e é aceita mesmo que o serviço de ML esteja fora do ar (RNF02): fica
 * guardada no banco e na fila até um worker de ML processar.
 */
public class SolicitacaoTreinamento {

    public static final int MIN_AMOSTRAS = 500;
    public static final int MAX_AMOSTRAS = 50_000;

    private final UUID id;
    private final String descricao;
    private final int quantidadeAmostras;
    private final String solicitadoPor;
    private StatusTreinamento status;
    private int progresso;
    private String mensagem;
    private MetricasModelo metricas;
    private Instant enviadaFilaEm;
    private final Instant criadaEm;
    private Instant atualizadaEm;
    private final List<EventoTreinamento> eventos;

    private SolicitacaoTreinamento(UUID id, String descricao, int quantidadeAmostras, String solicitadoPor,
                                   StatusTreinamento status, int progresso, String mensagem, MetricasModelo metricas,
                                   Instant enviadaFilaEm, Instant criadaEm, Instant atualizadaEm,
                                   List<EventoTreinamento> eventos) {
        this.id = id;
        this.descricao = Validacao.texto(descricao, "Descrição", 300);
        if (quantidadeAmostras < MIN_AMOSTRAS || quantidadeAmostras > MAX_AMOSTRAS) {
            throw new DadosInvalidosException(
                    "Quantidade de amostras deve estar entre " + MIN_AMOSTRAS + " e " + MAX_AMOSTRAS);
        }
        this.quantidadeAmostras = quantidadeAmostras;
        this.solicitadoPor = Validacao.texto(solicitadoPor, "Solicitante", 120);
        this.status = status;
        this.progresso = progresso;
        this.mensagem = mensagem;
        this.metricas = metricas;
        this.enviadaFilaEm = enviadaFilaEm;
        this.criadaEm = criadaEm;
        this.atualizadaEm = atualizadaEm;
        this.eventos = new ArrayList<>(eventos);
    }

    public static SolicitacaoTreinamento nova(String descricao, int quantidadeAmostras, String solicitadoPor) {
        Instant agora = Instant.now();
        var evento = EventoTreinamento.de(StatusTreinamento.PENDENTE, 0,
                "Solicitação recebida, aguardando o serviço de ML");
        return new SolicitacaoTreinamento(UUID.randomUUID(), descricao, quantidadeAmostras, solicitadoPor,
                StatusTreinamento.PENDENTE, 0, evento.mensagem(), null, null, agora, agora, List.of(evento));
    }

    public static SolicitacaoTreinamento restaurar(UUID id, String descricao, int quantidadeAmostras,
                                                   String solicitadoPor, StatusTreinamento status, int progresso,
                                                   String mensagem, MetricasModelo metricas, Instant enviadaFilaEm,
                                                   Instant criadaEm, Instant atualizadaEm,
                                                   List<EventoTreinamento> eventos) {
        return new SolicitacaoTreinamento(id, descricao, quantidadeAmostras, solicitadoPor, status, progresso,
                mensagem, metricas, enviadaFilaEm, criadaEm, atualizadaEm, eventos);
    }

    /**
     * Aplica uma atualização vinda do ml-worker.
     *
     * @return false quando o evento é ignorado: chegou fora de ordem, repetido, ou a solicitação já
     *     terminou. A mensageria entrega "pelo menos uma vez", então isso precisa ser tolerado.
     */
    public boolean aplicar(StatusTreinamento novoStatus, int novoProgresso, String novaMensagem,
                           MetricasModelo novasMetricas) {
        if (novoStatus == null || !status.podeIrPara(novoStatus)) {
            return false;
        }
        if (novoStatus == StatusTreinamento.EM_ANDAMENTO && status == StatusTreinamento.EM_ANDAMENTO
                && novoProgresso <= progresso) {
            return false;
        }
        this.progresso = switch (novoStatus) {
            case CONCLUIDO -> 100;
            case FALHOU -> progresso;
            default -> Math.clamp(novoProgresso, 0, 100);
        };
        this.status = novoStatus;
        this.mensagem = novaMensagem;
        if (novasMetricas != null) {
            this.metricas = novasMetricas;
        }
        this.atualizadaEm = Instant.now();
        this.eventos.add(EventoTreinamento.de(novoStatus, this.progresso, novaMensagem));
        return true;
    }

    public void marcarEnviadaParaFila() {
        this.enviadaFilaEm = Instant.now();
    }

    public boolean enviadaParaFila() {
        return enviadaFilaEm != null;
    }

    public UUID getId() { return id; }
    public String getDescricao() { return descricao; }
    public int getQuantidadeAmostras() { return quantidadeAmostras; }
    public String getSolicitadoPor() { return solicitadoPor; }
    public StatusTreinamento getStatus() { return status; }
    public int getProgresso() { return progresso; }
    public String getMensagem() { return mensagem; }
    public MetricasModelo getMetricas() { return metricas; }
    public Instant getEnviadaFilaEm() { return enviadaFilaEm; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public List<EventoTreinamento> getEventos() { return Collections.unmodifiableList(eventos); }
}
