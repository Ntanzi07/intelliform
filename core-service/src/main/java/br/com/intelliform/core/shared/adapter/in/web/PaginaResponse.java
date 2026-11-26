package br.com.intelliform.core.shared.adapter.in.web;

import br.com.intelliform.core.shared.domain.Pagina;

import java.util.List;
import java.util.function.Function;

/** Formato JSON das listas paginadas. */
public record PaginaResponse<T>(List<T> itens, int pagina, int tamanho, long total, int totalPaginas) {

    public static <D, T> PaginaResponse<T> de(Pagina<D> pagina, Function<D, T> conversor) {
        Pagina<T> convertida = pagina.map(conversor);
        return new PaginaResponse<>(convertida.itens(), convertida.pagina(), convertida.tamanho(),
                convertida.total(), convertida.totalPaginas());
    }
}
