package br.com.intelliform.core.curso.application.port.in;

import br.com.intelliform.core.curso.domain.Nivel;

/** Filtros opcionais da listagem de cursos; campos nulos ou vazios são ignorados. */
public record FiltroCurso(String busca, String area, Nivel nivel) {
}
