package br.com.intelliform.core.recomendacao.application.service;

import br.com.intelliform.core.avaliacao.application.port.in.AvaliarCompetenciaUseCase;
import br.com.intelliform.core.avaliacao.domain.Avaliacao;
import br.com.intelliform.core.avaliacao.domain.RespostasAvaliacao;
import br.com.intelliform.core.colaborador.application.port.in.ConsultarColaboradorUseCase;
import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.curso.application.port.in.ConsultarCursoUseCase;
import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.recomendacao.application.port.out.MotorDeRecomendacao;
import br.com.intelliform.core.recomendacao.domain.CursoRecomendado;
import br.com.intelliform.core.recomendacao.domain.MotorIndisponivelException;
import br.com.intelliform.core.recomendacao.domain.PerfilRecomendacao;
import br.com.intelliform.core.recomendacao.domain.Recomendacao;
import br.com.intelliform.core.recomendacao.domain.RegraBasicaDeRecomendacaoTest;
import br.com.intelliform.core.shared.domain.Pagina;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecomendacaoServiceTest {

    @Mock
    private ConsultarColaboradorUseCase colaboradores;
    @Mock
    private AvaliarCompetenciaUseCase avaliacoes;
    @Mock
    private ConsultarCursoUseCase cursos;
    @Mock
    private MotorDeRecomendacao motor;

    @InjectMocks
    private RecomendacaoService service;

    private final Colaborador bruno = Colaborador.novo("Bruno", "bruno@empresa.com", "Dev Pleno", "Tecnologia", 4);

    @BeforeEach
    void setUp() {
        when(colaboradores.buscarPorId(bruno.getId())).thenReturn(bruno);
        when(cursos.listar(any(), eq(0), eq(100)))
                .thenReturn(new Pagina<>(RegraBasicaDeRecomendacaoTest.CATALOGO, 0, 100, 5));
    }

    @Test
    void usaONivelEAAreaDaUltimaAvaliacaoESemDadosPessoais() {
        var avaliacao = new Avaliacao(UUID.randomUUID(), bruno.getId(), new RespostasAvaliacao("Dados", 4, 80, 85, 3, 4),
                Nivel.AVANCADO, 0.8, "v1", Instant.now());
        when(avaliacoes.historico(bruno.getId())).thenReturn(List.of(avaliacao));
        when(motor.recomendar(any(), any(), anyInt())).thenReturn(List.of());

        Recomendacao r = service.recomendar(bruno.getId());

        ArgumentCaptor<PerfilRecomendacao> perfil = ArgumentCaptor.forClass(PerfilRecomendacao.class);
        verify(motor).recomendar(perfil.capture(), any(), eq(3));
        assertThat(perfil.getValue().nivel()).isEqualTo(Nivel.AVANCADO);
        assertThat(perfil.getValue().area()).isEqualTo("Dados");
        assertThat(perfil.getValue().toString()).doesNotContain("Bruno", "bruno@empresa.com");
        assertThat(r.origem()).isEqualTo(Recomendacao.Origem.IA_RAG);
    }

    @Test
    void semAvaliacaoConsideraBasicoEAreaPeloDepartamento() {
        when(avaliacoes.historico(bruno.getId())).thenReturn(List.of());
        when(motor.recomendar(any(), any(), anyInt())).thenReturn(List.of());

        Recomendacao r = service.recomendar(bruno.getId());

        assertThat(r.nivelConsiderado()).isEqualTo(Nivel.BASICO);
        assertThat(r.areaConsiderada()).isEqualTo("Programação");
    }

    @Test
    void rnf04_iaForaDoArAindaDevolveRecomendacaoBasicaComAviso() {
        when(avaliacoes.historico(bruno.getId())).thenReturn(List.of());
        when(motor.recomendar(any(), any(), anyInt()))
                .thenThrow(new MotorIndisponivelException("rag-service fora", null));

        Recomendacao r = service.recomendar(bruno.getId());

        assertThat(r.origem()).isEqualTo(Recomendacao.Origem.REGRA_BASICA);
        assertThat(r.aviso()).contains("indisponível");
        assertThat(r.itens()).hasSize(3).extracting(CursoRecomendado::justificativa).doesNotContainNull();
    }
}
