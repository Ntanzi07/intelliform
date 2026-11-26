package br.com.intelliform.core.avaliacao.domain;

import br.com.intelliform.core.shared.domain.DadosInvalidosException;

import java.util.Set;

/** Respostas da avaliação. Os anos de experiência vêm do cadastro do colaborador. */
public record RespostasAvaliacao(
        String area,
        int anosExperiencia,
        double notaTeorica,
        double notaPratica,
        int cursosConcluidos,
        int autoavaliacao) {

    public static final Set<String> AREAS = Set.of("Programação", "Dados", "Liderança", "Compliance", "Outra");

    public RespostasAvaliacao {
        if (!AREAS.contains(area)) {
            throw new DadosInvalidosException("Área inválida: " + area);
        }
        nota(notaTeorica, "Nota teórica");
        nota(notaPratica, "Nota prática");
        if (cursosConcluidos < 0 || anosExperiencia < 0) {
            throw new DadosInvalidosException("Valores não podem ser negativos");
        }
        if (autoavaliacao < 1 || autoavaliacao > 5) {
            throw new DadosInvalidosException("Autoavaliação deve estar entre 1 e 5");
        }
    }

    private static void nota(double valor, String campo) {
        if (valor < 0 || valor > 100) {
            throw new DadosInvalidosException(campo + " deve estar entre 0 e 100");
        }
    }
}
