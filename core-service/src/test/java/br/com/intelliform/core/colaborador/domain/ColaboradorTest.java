package br.com.intelliform.core.colaborador.domain;

import br.com.intelliform.core.shared.domain.DadosInvalidosException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ColaboradorTest {

    @Test
    void deveCriarColaboradorNormalizandoEmailEEspacos() {
        Colaborador c = Colaborador.novo("  Ana Souza ", "Ana.Souza@Empresa.com", "Dev", "TI", 2);

        assertThat(c.getId()).isNotNull();
        assertThat(c.getNome()).isEqualTo("Ana Souza");
        assertThat(c.getEmail()).isEqualTo("ana.souza@empresa.com");
        assertThat(c.getCriadoEm()).isEqualTo(c.getAtualizadoEm());
    }

    @Test
    void deveRejeitarEmailInvalido() {
        assertThatThrownBy(() -> Colaborador.novo("Ana", "ana-sem-arroba", "Dev", "TI", 2))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("E-mail inválido");
    }

    @Test
    void deveRejeitarNomeVazio() {
        assertThatThrownBy(() -> Colaborador.novo(" ", "ana@empresa.com", "Dev", "TI", 2))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessage("Nome é obrigatório");
    }

    @Test
    void deveRejeitarAnosDeExperienciaNegativos() {
        assertThatThrownBy(() -> Colaborador.novo("Ana", "ana@empresa.com", "Dev", "TI", -1))
                .isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    void atualizarDeveMudarDadosEDataDeAtualizacao() throws InterruptedException {
        Colaborador c = Colaborador.novo("Ana", "ana@empresa.com", "Dev Jr", "TI", 1);
        Thread.sleep(2);

        c.atualizar("Ana", "ana@empresa.com", "Dev Pleno", "TI", 3);

        assertThat(c.getCargo()).isEqualTo("Dev Pleno");
        assertThat(c.getAnosExperiencia()).isEqualTo(3);
        assertThat(c.getAtualizadoEm()).isAfter(c.getCriadoEm());
    }
}
