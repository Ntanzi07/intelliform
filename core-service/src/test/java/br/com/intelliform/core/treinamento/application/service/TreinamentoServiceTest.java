package br.com.intelliform.core.treinamento.application.service;

import br.com.intelliform.core.treinamento.application.port.out.FilaDeTreinamento;
import br.com.intelliform.core.treinamento.application.port.out.TreinamentoRepository;
import br.com.intelliform.core.treinamento.domain.MetricasModelo;
import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;
import br.com.intelliform.core.treinamento.domain.StatusTreinamento;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;

import java.net.ConnectException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TreinamentoServiceTest {

    @Mock
    private TreinamentoRepository repository;
    @Mock
    private FilaDeTreinamento fila;

    @InjectMocks
    private TreinamentoService service;

    @Test
    void solicitarGravaAntesDePublicarEMarcaComoEnviada() {
        when(repository.salvar(any())).thenAnswer(inv -> inv.getArgument(0));
        when(fila.publicar(any())).thenReturn(true);

        SolicitacaoTreinamento s = service.solicitar("Retreino", 2000, "Nathan");

        InOrder ordem = inOrder(repository, fila);
        ordem.verify(repository).salvar(any());
        ordem.verify(fila).publicar(s);
        ordem.verify(repository).marcarEnviada(s.getId());
        assertThat(s.enviadaParaFila()).isTrue();
    }

    @Test
    void rnf02_rabbitForaDoArAindaAceitaASolicitacao() {
        when(repository.salvar(any())).thenAnswer(inv -> inv.getArgument(0));
        when(fila.publicar(any())).thenThrow(new AmqpConnectException(new ConnectException("Connection refused")));

        SolicitacaoTreinamento s = service.solicitar("Retreino", 2000, "Nathan");

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.PENDENTE);
        assertThat(s.enviadaParaFila()).isFalse();
        verify(repository, never()).marcarEnviada(any());
    }

    @Test
    void reenvioPublicaAsSolicitacoesQueFicaramNoBanco() {
        SolicitacaoTreinamento a = SolicitacaoTreinamento.nova("A", 1000, "Nathan");
        SolicitacaoTreinamento b = SolicitacaoTreinamento.nova("B", 1000, "Nathan");
        // só pede ao banco o que foi criado antes da carência (evita publicar em dobro)
        when(repository.listarNaoEnviadas(argThat(limite -> limite.isBefore(java.time.Instant.now()
                .minus(TreinamentoService.CARENCIA_REENVIO).plusSeconds(1))), eq(20))).thenReturn(List.of(a, b));
        when(fila.publicar(a)).thenReturn(true);
        when(fila.publicar(b)).thenReturn(false);

        int enviadas = service.reenviarPendentes();

        assertThat(enviadas).isEqualTo(1);
        verify(repository).marcarEnviada(a.getId());
        verify(repository, never()).marcarEnviada(b.getId());
    }

    @Test
    void atualizarAplicaOEventoESalva() {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("Retreino", 2000, "Nathan");
        when(repository.buscarPorId(s.getId())).thenReturn(Optional.of(s));

        service.atualizar(s.getId(), StatusTreinamento.CONCLUIDO, 100, "Pronto", new MetricasModelo("v-1", 0.8, 0.7));

        verify(repository).salvar(s);
        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.CONCLUIDO);
    }

    @Test
    void eventoIgnoradoNaoSalvaNada() {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("Retreino", 2000, "Nathan");
        s.aplicar(StatusTreinamento.CONCLUIDO, 100, "Pronto", null);
        when(repository.buscarPorId(s.getId())).thenReturn(Optional.of(s));

        service.atualizar(s.getId(), StatusTreinamento.EM_ANDAMENTO, 50, "atrasado", null);

        verify(repository, never()).salvar(any());
    }
}
