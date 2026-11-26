package br.com.intelliform.core.recomendacao.domain;

import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.curso.domain.Nivel;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class RegraBasicaDeRecomendacaoTest {

    public static final List<Curso> CATALOGO = List.of(
            Curso.novo("Lógica de Programação com Java", "x", "Programação", Nivel.BASICO, 40),
            Curso.novo("APIs REST com Spring Boot", "x", "Programação", Nivel.INTERMEDIARIO, 32),
            Curso.novo("Arquitetura de Microsserviços", "x", "Programação", Nivel.AVANCADO, 24),
            Curso.novo("Introdução à Análise de Dados", "x", "Dados", Nivel.BASICO, 20),
            Curso.novo("Segurança da Informação e LGPD", "x", "Compliance", Nivel.BASICO, 16));

    @Test
    void intermediarioRecebeCursosDaAreaSemRepetirNivelEOObrigatorio() {
        var perfil = new PerfilRecomendacao("Dev Pleno", "Tecnologia", 4, Nivel.INTERMEDIARIO, "Programação");

        List<String> titulos = RegraBasicaDeRecomendacao.recomendar(perfil, CATALOGO, 3).stream()
                .map(r -> r.curso().getTitulo()).toList();

        assertThat(titulos).containsExactly("APIs REST com Spring Boot", "Arquitetura de Microsserviços",
                "Segurança da Informação e LGPD");
    }

    @Test
    void nuncaRecomendaNivelJaDominadoNaPropriaArea() {
        var perfil = new PerfilRecomendacao("Dev Sênior", "Tecnologia", 9, Nivel.AVANCADO, "Programação");

        assertThat(RegraBasicaDeRecomendacao.recomendar(perfil, CATALOGO, 5))
                .extracting(r -> r.curso().getTitulo())
                .doesNotContain("Lógica de Programação com Java", "APIs REST com Spring Boot")
                .contains("Introdução à Análise de Dados");
    }

    @Test
    void todaRecomendacaoBasicaTemJustificativaEFonte() {
        var perfil = new PerfilRecomendacao("Analista", "Dados", 2, Nivel.BASICO, "Dados");

        assertThat(RegraBasicaDeRecomendacao.recomendar(perfil, CATALOGO, 3))
                .allSatisfy(r -> {
                    assertThat(r.justificativa()).isNotBlank();
                    assertThat(r.fontes()).isNotEmpty();
                });
    }
}
