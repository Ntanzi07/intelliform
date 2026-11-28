package br.com.intelliform.core.avaliacao.application.service;

import br.com.intelliform.core.avaliacao.application.port.in.AvaliarCompetenciaUseCase.DadosAvaliacao;
import br.com.intelliform.core.avaliacao.application.port.out.AvaliacaoRepository;
import br.com.intelliform.core.avaliacao.application.port.out.ClassificadorDeCompetencia;
import br.com.intelliform.core.avaliacao.domain.Avaliacao;
import br.com.intelliform.core.avaliacao.domain.ClassificadorIndisponivelException;
import br.com.intelliform.core.avaliacao.domain.RespostasAvaliacao;
import br.com.intelliform.core.avaliacao.domain.ResultadoClassificacao;
import br.com.intelliform.core.colaborador.application.port.in.ConsultarColaboradorUseCase;
import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.shared.domain.RecursoNaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvaliacaoServiceTest {

    @Mock
    private ConsultarColaboradorUseCase colaboradores;
    @Mock
    private ClassificadorDeCompetencia classificador;
    @Mock
    private AvaliacaoRepository repository;

    @InjectMocks
    private AvaliacaoService service;

    private final Colaborador ana = Colaborador.novo("Ana", "ana@empresa.com", "Dev", "TI", 6);
    private final DadosAvaliacao dados = new DadosAvaliacao("Programação", 80, 90, 5, 4);

    @Test
    void avaliarUsaAnosDoCadastroESalvaONivelDoModelo() {
        when(colaboradores.buscarPorId(ana.getId())).thenReturn(ana);
        when(classificador.classificar(any())).thenReturn(
                new ResultadoClassificacao(Nivel.AVANCADO, 0.91, Map.of("AVANCADO", 0.91), "v1"));
        when(repository.salvar(any())).thenAnswer(inv -> inv.getArgument(0));

        Avaliacao avaliacao = service.avaliar(ana.getId(), dados);

        ArgumentCaptor<RespostasAvaliacao> enviado = ArgumentCaptor.forClass(RespostasAvaliacao.class);
        verify(classificador).classificar(enviado.capture());
        assertThat(enviado.getValue().anosExperiencia()).isEqualTo(6);
        assertThat(avaliacao.nivel()).isEqualTo(Nivel.AVANCADO);
        assertThat(avaliacao.modeloVersao()).isEqualTo("v1");
    }

    @Test
    void colaboradorInexistenteNemChamaOModelo() {
        UUID id = UUID.randomUUID();
        when(colaboradores.buscarPorId(id)).thenThrow(new RecursoNaoEncontradoException("Colaborador", id));

        assertThatThrownBy(() -> service.avaliar(id, dados)).isInstanceOf(RecursoNaoEncontradoException.class);
        verifyNoInteractions(classificador);
    }

    @Test
    void mlForaDoArNaoSalvaAvaliacao() {
        when(colaboradores.buscarPorId(ana.getId())).thenReturn(ana);
        when(classificador.classificar(any())).thenThrow(new ClassificadorIndisponivelException("fora", null));

        assertThatThrownBy(() -> service.avaliar(ana.getId(), dados))
                .isInstanceOf(ClassificadorIndisponivelException.class);
        verify(repository, never()).salvar(any());
    }
}
