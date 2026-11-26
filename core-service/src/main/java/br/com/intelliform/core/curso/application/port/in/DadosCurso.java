package br.com.intelliform.core.curso.application.port.in;

import br.com.intelliform.core.curso.domain.Nivel;

public record DadosCurso(String titulo, String descricao, String area, Nivel nivel, int cargaHoras) {
}
