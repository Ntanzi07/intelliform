package br.com.intelliform.core.avaliacao.domain;

import br.com.intelliform.core.shared.domain.DadosInvalidosException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RespostasAvaliacaoTest {

    @Test
    void aceitaRespostasValidas() {
        assertThatCode(() -> new RespostasAvaliacao("Dados", 3, 70, 80, 2, 4)).doesNotThrowAnyException();
    }

    @Test
    void rejeitaAreaDesconhecida() {
        assertThatThrownBy(() -> new RespostasAvaliacao("Astrologia", 3, 70, 80, 2, 4))
                .isInstanceOf(DadosInvalidosException.class).hasMessageContaining("Área inválida");
    }

    @Test
    void rejeitaNotaAcimaDe100() {
        assertThatThrownBy(() -> new RespostasAvaliacao("Dados", 3, 101, 80, 2, 4))
                .isInstanceOf(DadosInvalidosException.class).hasMessageContaining("Nota teórica");
    }

    @Test
    void rejeitaAutoavaliacaoForaDaEscala() {
        assertThatThrownBy(() -> new RespostasAvaliacao("Dados", 3, 70, 80, 2, 6))
                .isInstanceOf(DadosInvalidosException.class);
    }
}
