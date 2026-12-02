package br.com.intelliform.core.recomendacao.domain;

import br.com.intelliform.core.curso.domain.Nivel;

/**
 * O que a IA precisa saber do colaborador. Sem nome, e-mail ou id: dados pessoais não saem do
 * core-service (Norma de Compliance, "Uso de inteligência artificial").
 */
public record PerfilRecomendacao(String cargo, String departamento, int anosExperiencia, Nivel nivel, String area) {
}
