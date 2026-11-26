package br.com.intelliform.core.recomendacao.domain;

import br.com.intelliform.core.curso.domain.Curso;

import java.util.List;

/** Um curso recomendado, com a justificativa e de onde ela veio. */
public record CursoRecomendado(Curso curso, String justificativa, List<Fonte> fontes) {

    public record Fonte(String documento, String secao) {
    }
}
