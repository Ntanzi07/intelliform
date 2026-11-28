package br.com.intelliform.core.treinamento.domain;

/** Ciclo de vida de uma solicitação de treinamento (RF05). */
public enum StatusTreinamento {
    PENDENTE,
    EM_ANDAMENTO,
    CONCLUIDO,
    FALHOU;

    public boolean finalizado() {
        return this == CONCLUIDO || this == FALHOU;
    }

    /** Transições válidas: PENDENTE → EM_ANDAMENTO → CONCLUIDO/FALHOU (pode falhar direto de PENDENTE). */
    public boolean podeIrPara(StatusTreinamento novo) {
        return switch (this) {
            case PENDENTE -> novo != PENDENTE;
            case EM_ANDAMENTO -> novo == EM_ANDAMENTO || novo.finalizado();
            case CONCLUIDO, FALHOU -> false;
        };
    }
}
