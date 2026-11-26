package br.com.intelliform.core.curso.adapter.in.web;

import br.com.intelliform.core.curso.application.port.in.DadosCurso;
import br.com.intelliform.core.curso.domain.Nivel;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CursoRequest(
        @NotBlank String titulo,
        @NotBlank String descricao,
        @NotBlank String area,
        @NotNull Nivel nivel,
        @NotNull @Min(1) Integer cargaHoras) {

    DadosCurso paraDados() {
        return new DadosCurso(titulo, descricao, area, nivel, cargaHoras);
    }
}
