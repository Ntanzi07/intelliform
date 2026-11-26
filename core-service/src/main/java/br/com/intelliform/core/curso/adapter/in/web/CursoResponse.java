package br.com.intelliform.core.curso.adapter.in.web;

import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.curso.domain.Nivel;

import java.time.Instant;
import java.util.UUID;

public record CursoResponse(UUID id, String titulo, String descricao, String area, Nivel nivel, int cargaHoras,
                            Instant criadoEm, Instant atualizadoEm) {

    static CursoResponse de(Curso c) {
        return new CursoResponse(c.getId(), c.getTitulo(), c.getDescricao(), c.getArea(), c.getNivel(),
                c.getCargaHoras(), c.getCriadoEm(), c.getAtualizadoEm());
    }
}
