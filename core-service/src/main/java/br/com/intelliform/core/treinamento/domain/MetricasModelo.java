package br.com.intelliform.core.treinamento.domain;

/** Qualidade do modelo treinado, informada pelo ml-worker ao concluir. */
public record MetricasModelo(String modeloVersao, Double acuracia, Double f1Macro) {
}
