package br.com.intelliform.core.shared.domain;

import java.util.List;
import java.util.function.Function;

/** Página de resultados, sem depender do Spring Data no domínio. */
public record Pagina<T>(List<T> itens, int pagina, int tamanho, long total) {

    public int totalPaginas() {
        return tamanho == 0 ? 0 : (int) Math.ceil((double) total / tamanho);
    }

    public <R> Pagina<R> map(Function<T, R> conversor) {
        return new Pagina<>(itens.stream().map(conversor).toList(), pagina, tamanho, total);
    }
}
