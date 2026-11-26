package br.com.intelliform.core.recomendacao.domain;

import br.com.intelliform.core.curso.domain.Curso;

import java.util.Comparator;
import java.util.List;

/**
 * Recomendação sem IA, usada quando o rag-service está fora do ar (RNF04).
 *
 * <p>Segue a Política de Desenvolvimento de forma simples: cursos da área do colaborador no nível
 * dele ou no próximo, nunca abaixo; completa com o curso obrigatório de LGPD e outros do mesmo nível.
 */
public final class RegraBasicaDeRecomendacao {

    static final String CURSO_OBRIGATORIO = "Segurança da Informação e LGPD";

    private RegraBasicaDeRecomendacao() {
    }

    public static List<CursoRecomendado> recomendar(PerfilRecomendacao perfil, List<Curso> catalogo, int limite) {
        Comparator<Curso> prioridade = Comparator
                .comparingInt((Curso c) -> mesmaArea(perfil, c) ? 0 : 1)
                .thenComparingInt(c -> c.getTitulo().equals(CURSO_OBRIGATORIO) ? 0 : 1)
                .thenComparingInt(c -> Math.abs(c.getNivel().ordinal() - perfil.nivel().ordinal()))
                .thenComparing(Curso::getTitulo);

        return catalogo.stream()
                .filter(c -> permitido(perfil, c))
                .sorted(prioridade)
                .limit(limite)
                .map(c -> new CursoRecomendado(c, justificar(perfil, c),
                        List.of(new CursoRecomendado.Fonte("Política de Desenvolvimento Profissional",
                                "Como escolher os cursos"))))
                .toList();
    }

    /** Mesma regra do rag-service: não repetir nível já dominado na própria área. */
    public static boolean permitido(PerfilRecomendacao perfil, Curso curso) {
        return !(mesmaArea(perfil, curso) && curso.getNivel().ordinal() < perfil.nivel().ordinal());
    }

    private static boolean mesmaArea(PerfilRecomendacao perfil, Curso curso) {
        return curso.getArea().equalsIgnoreCase(perfil.area());
    }

    private static String justificar(PerfilRecomendacao perfil, Curso curso) {
        if (curso.getTitulo().equals(CURSO_OBRIGATORIO)) {
            return "Curso obrigatório para todos os colaboradores.";
        }
        if (!mesmaArea(perfil, curso)) {
            return "Curso complementar em " + curso.getArea() + ".";
        }
        String relacao = curso.getNivel() == perfil.nivel() ? "do seu nível atual" : "de um nível acima do seu";
        return "Curso " + relacao + " na sua área (" + curso.getArea() + ").";
    }
}
