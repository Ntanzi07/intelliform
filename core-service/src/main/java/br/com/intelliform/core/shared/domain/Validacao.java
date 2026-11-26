package br.com.intelliform.core.shared.domain;

import java.util.regex.Pattern;

/** Validações reutilizadas pelas entidades de domínio. */
public final class Validacao {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private Validacao() {
    }

    public static String texto(String valor, String campo, int tamanhoMaximo) {
        if (valor == null || valor.isBlank()) {
            throw new DadosInvalidosException(campo + " é obrigatório");
        }
        String limpo = valor.trim();
        if (limpo.length() > tamanhoMaximo) {
            throw new DadosInvalidosException(campo + " deve ter no máximo " + tamanhoMaximo + " caracteres");
        }
        return limpo;
    }

    public static String email(String valor) {
        String limpo = texto(valor, "E-mail", 160).toLowerCase();
        if (!EMAIL.matcher(limpo).matches()) {
            throw new DadosInvalidosException("E-mail inválido: " + valor);
        }
        return limpo;
    }

    public static int minimo(int valor, int minimo, String campo) {
        if (valor < minimo) {
            throw new DadosInvalidosException(campo + " deve ser no mínimo " + minimo);
        }
        return valor;
    }
}
