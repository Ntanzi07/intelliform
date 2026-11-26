package br.com.intelliform.core.treinamento.domain;

import br.com.intelliform.core.shared.domain.DadosInvalidosException;
import org.junit.jupiter.api.Test;

import static br.com.intelliform.core.treinamento.domain.StatusTreinamento.CONCLUIDO;
import static br.com.intelliform.core.treinamento.domain.StatusTreinamento.EM_ANDAMENTO;
import static br.com.intelliform.core.treinamento.domain.StatusTreinamento.FALHOU;
import static br.com.intelliform.core.treinamento.domain.StatusTreinamento.PENDENTE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SolicitacaoTreinamentoTest {

    private SolicitacaoTreinamento nova() {
        return SolicitacaoTreinamento.nova("Retreino trimestral", 2000, "Nathan");
    }

    @Test
    void nasceComoPendenteNaoEnviadaEComUmEvento() {
        SolicitacaoTreinamento s = nova();

        assertThat(s.getStatus()).isEqualTo(PENDENTE);
        assertThat(s.getProgresso()).isZero();
        assertThat(s.enviadaParaFila()).isFalse();
        assertThat(s.getEventos()).hasSize(1);
    }

    @Test
    void rejeitaQuantidadeDeAmostrasForaDoLimite() {
        assertThatThrownBy(() -> SolicitacaoTreinamento.nova("x", 100, "Nathan"))
                .isInstanceOf(DadosInvalidosException.class).hasMessageContaining("500");
    }

    @Test
    void percorreOCicloCompletoAteConcluir() {
        SolicitacaoTreinamento s = nova();

        assertThat(s.aplicar(EM_ANDAMENTO, 10, "Gerando dados", null)).isTrue();
        assertThat(s.aplicar(EM_ANDAMENTO, 50, "Treinando", null)).isTrue();
        assertThat(s.aplicar(CONCLUIDO, 100, "Pronto", new MetricasModelo("v-1", 0.83, 0.81))).isTrue();

        assertThat(s.getStatus()).isEqualTo(CONCLUIDO);
        assertThat(s.getProgresso()).isEqualTo(100);
        assertThat(s.getMetricas().acuracia()).isEqualTo(0.83);
        assertThat(s.getEventos()).extracting(EventoTreinamento::status)
                .containsExactly(PENDENTE, EM_ANDAMENTO, EM_ANDAMENTO, CONCLUIDO);
    }

    @Test
    void ignoraEventoDeProgressoAtrasadoOuRepetido() {
        SolicitacaoTreinamento s = nova();
        s.aplicar(EM_ANDAMENTO, 50, "Treinando", null);

        assertThat(s.aplicar(EM_ANDAMENTO, 30, "atrasado", null)).isFalse();
        assertThat(s.aplicar(EM_ANDAMENTO, 50, "repetido", null)).isFalse();
        assertThat(s.getProgresso()).isEqualTo(50);
    }

    @Test
    void naoMudaDepoisDeFinalizada() {
        SolicitacaoTreinamento s = nova();
        s.aplicar(CONCLUIDO, 100, "Pronto", null);

        assertThat(s.aplicar(EM_ANDAMENTO, 90, "atrasado", null)).isFalse();
        assertThat(s.aplicar(FALHOU, 0, "atrasado", null)).isFalse();
        assertThat(s.getStatus()).isEqualTo(CONCLUIDO);
    }

    @Test
    void falhaMantemOProgressoAlcancado() {
        SolicitacaoTreinamento s = nova();
        s.aplicar(EM_ANDAMENTO, 50, "Treinando", null);

        s.aplicar(FALHOU, 0, "Falha no treinamento", null);

        assertThat(s.getStatus()).isEqualTo(FALHOU);
        assertThat(s.getProgresso()).isEqualTo(50);
    }
}
