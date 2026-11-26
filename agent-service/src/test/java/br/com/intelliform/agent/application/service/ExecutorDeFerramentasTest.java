package br.com.intelliform.agent.application.service;

import br.com.intelliform.agent.application.port.out.CorePort;
import br.com.intelliform.agent.application.port.out.CorePort.ColaboradorResumo;
import br.com.intelliform.agent.application.port.out.Repositorios.AcompanhamentoRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.AuditoriaRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.PropostaRepository;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.RegistroDeAuditoria;
import br.com.intelliform.agent.domain.UsuarioAutenticado;
import br.com.intelliform.agent.domain.UsuarioAutenticado.Papel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutorDeFerramentasTest {

    @Mock
    private CorePort core;
    @Mock
    private PropostaRepository propostas;
    @Mock
    private AcompanhamentoRepository acompanhamentos;
    @Mock
    private AuditoriaRepository auditoria;

    private ExecutorDeFerramentas executor;

    private final ColaboradorResumo ana = new ColaboradorResumo(UUID.randomUUID(), "Ana Souza",
            "ana.souza@empresa.com", "Desenvolvedora Júnior", "Tecnologia", 1);

    @BeforeEach
    void setUp() {
        Clock hoje = Clock.fixed(Instant.parse("2026-11-26T12:00:00Z"), ZoneOffset.UTC);
        executor = new ExecutorDeFerramentas(core, propostas, acompanhamentos, auditoria, hoje);
    }

    private ContextoDaConversa como(Papel papel) {
        return new ContextoDaConversa(new UsuarioAutenticado("u1", "Teste", "t@x.com", papel));
    }

    @Test
    void colaboradorNaoConsultaOutrosColaboradoresEATentativaEAuditada() {
        ContextoDaConversa ctx = como(Papel.COLABORADOR);

        String resposta = executor.consultarColaborador(ctx, "Ana Souza");

        assertThat(resposta).startsWith("ACESSO NEGADO");
        verifyNoInteractions(core);
        ArgumentCaptor<RegistroDeAuditoria> registro = ArgumentCaptor.forClass(RegistroDeAuditoria.class);
        verify(auditoria).registrar(registro.capture());
        assertThat(registro.getValue().permitido()).isFalse();
        assertThat(ctx.ferramentasUsadas()).extracting(ContextoDaConversa.FerramentaUsada::permitida).containsExactly(false);
    }

    @Test
    void gestorVeOColaboradorComEmailMascarado() {
        when(core.buscarColaboradores("Ana Souza")).thenReturn(List.of(ana));
        when(core.ultimoNivel(ana.id())).thenReturn(Optional.of("INTERMEDIARIO"));

        String resposta = executor.consultarColaborador(como(Papel.GESTOR), "Ana Souza");

        assertThat(resposta).contains("Desenvolvedora Júnior", "INTERMEDIARIO", "a***@empresa.com")
                .doesNotContain("ana.souza@empresa.com", ana.id().toString());
    }

    @Test
    void nomeAmbiguoPedeParaEscolher() {
        var anaLima = new ColaboradorResumo(UUID.randomUUID(), "Ana Lima", "al@x.com", "QA", "TI", 2);
        when(core.buscarColaboradores("Ana")).thenReturn(List.of(ana, anaLima));

        assertThat(executor.consultarColaborador(como(Papel.ADMIN), "Ana"))
                .contains("Mais de um colaborador", "Ana Souza", "Ana Lima");
    }

    @Test
    void agendarNaoExecutaApenasCriaProposta() {
        when(core.buscarColaboradores("Ana Souza")).thenReturn(List.of(ana));
        ContextoDaConversa ctx = como(Papel.GESTOR);

        String resposta = executor.proporAcompanhamento(ctx, "Ana Souza", "2026-12-10", "Revisar o PDI");

        assertThat(resposta).startsWith("PROPOSTA CRIADA");
        verify(propostas).salvar(any());
        verifyNoInteractions(acompanhamentos);
        assertThat(ctx.propostas()).singleElement().satisfies(p -> {
            assertThat(p.getStatus()).isEqualTo(PropostaDeAcao.Status.PENDENTE);
            assertThat(p.getParametros()).containsEntry("colaboradorId", ana.id().toString());
        });
    }

    @Test
    void naoPropoeAcompanhamentoNoPassado() {
        when(core.buscarColaboradores("Ana Souza")).thenReturn(List.of(ana));

        assertThat(executor.proporAcompanhamento(como(Papel.GESTOR), "Ana Souza", "2026-01-10", "PDI"))
                .contains("já passou");
        verify(propostas, never()).salvar(any());
    }

    @Test
    void gestorNaoPodeProporRetreinoDoModelo() {
        assertThat(executor.proporRetreino(como(Papel.GESTOR), "Novo trimestre", 3000)).startsWith("ACESSO NEGADO");
        verify(propostas, never()).salvar(any());
    }
}
