package br.com.intelliform.core.curso.domain;

import br.com.intelliform.core.shared.domain.DadosInvalidosException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CursoTest {

    @Test
    void deveCriarCursoValido() {
        Curso curso = Curso.novo("Java Básico", "Fundamentos", "Programação", Nivel.BASICO, 40);

        assertThat(curso.getId()).isNotNull();
        assertThat(curso.getNivel()).isEqualTo(Nivel.BASICO);
    }

    @Test
    void deveExigirNivel() {
        assertThatThrownBy(() -> Curso.novo("Java", "Fundamentos", "Programação", null, 40))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessage("Nível é obrigatório");
    }

    @Test
    void deveExigirCargaHorariaPositiva() {
        assertThatThrownBy(() -> Curso.novo("Java", "Fundamentos", "Programação", Nivel.BASICO, 0))
                .isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    void deveLimitarTamanhoDoTitulo() {
        String tituloLongo = "x".repeat(151);
        assertThatThrownBy(() -> Curso.novo(tituloLongo, "Fundamentos", "Programação", Nivel.BASICO, 10))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("150");
    }
}
