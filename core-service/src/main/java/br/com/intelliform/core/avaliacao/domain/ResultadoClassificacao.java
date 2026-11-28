package br.com.intelliform.core.avaliacao.domain;

import br.com.intelliform.core.curso.domain.Nivel;

import java.util.Map;

/** O que o classificador de ML devolve. */
public record ResultadoClassificacao(Nivel nivel, double confianca, Map<String, Double> probabilidades,
                                     String modeloVersao) {
}
