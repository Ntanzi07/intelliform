package br.com.intelliform.agent.application.service;

import br.com.intelliform.agent.application.port.out.CorePort;
import br.com.intelliform.agent.application.port.out.Repositorios.AcompanhamentoRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.AuditoriaRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.PropostaRepository;
import br.com.intelliform.agent.domain.Acompanhamento;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.ServicoExternoException;
import br.com.intelliform.agent.domain.UsuarioAutenticado;
import br.com.intelliform.agent.domain.UsuarioAutenticado.Papel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PropostaServiceTest {

    @Mock
    private PropostaRepository propostas;
    @Mock
    private AcompanhamentoRepository acompanhamentos;
    @Mock
    private AuditoriaRepository auditoria;
    @Mock
    private CorePort core;

    @InjectMocks
    private PropostaService service;

    private final UsuarioAutenticado gestora = new UsuarioAutenticado("u1", "Giulia", "g@x.com", Papel.GESTOR);
    private final UUID anaId = UUID.randomUUID();

    private PropostaDeAcao agendamento() {
        var p = PropostaDeAcao.nova(PropostaDeAcao.Tipo.AGENDAR_ACOMPANHAMENTO, "Agendar com Ana",
                Map.of("colaboradorId", anaId.toString(), "colaboradorNome", "Ana Souza",
                        "data", "2026-12-10", "objetivo", "PDI"), gestora);
        when(propostas.buscar(p.getId())).thenReturn(Optional.of(p));
        when(propostas.salvar(any())).thenAnswer(inv -> inv.getArgument(0));
        return p;
    }

    @Test
    void aprovarAgendaOAcompanhamento() {
        var p = agendamento();
        when(acompanhamentos.salvar(any())).thenAnswer(inv -> inv.getArgument(0));

        PropostaDeAcao resultado = service.aprovar(p.getId(), gestora);

        ArgumentCaptor<Acompanhamento> agendado = ArgumentCaptor.forClass(Acompanhamento.class);
        verify(acompanhamentos).salvar(agendado.capture());
        assertThat(agendado.getValue().data()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(agendado.getValue().colaboradorId()).isEqualTo(anaId);
        assertThat(resultado.getStatus()).isEqualTo(PropostaDeAcao.Status.EXECUTADA);
    }

    @Test
    void rejeitarNaoExecutaNada() {
        var p = agendamento();

        assertThat(service.rejeitar(p.getId(), gestora).getStatus()).isEqualTo(PropostaDeAcao.Status.REJEITADA);
        verifyNoInteractions(acompanhamentos, core);
    }

    @Test
    void retreinoAprovadoChamaOCoreEFalhaFicaRegistrada() {
        var admin = new UsuarioAutenticado("u9", "Nathan", "n@x.com", Papel.ADMIN);
        var p = PropostaDeAcao.nova(PropostaDeAcao.Tipo.SOLICITAR_RETREINO_MODELO, "Retreino",
                Map.of("descricao", "Trimestre", "quantidadeAmostras", "3000"), admin);
        when(propostas.buscar(p.getId())).thenReturn(Optional.of(p));
        when(propostas.salvar(any())).thenAnswer(inv -> inv.getArgument(0));
        when(core.solicitarTreinamento("Trimestre", 3000, "Nathan")).thenThrow(new ServicoExternoException("fora"));

        PropostaDeAcao resultado = service.aprovar(p.getId(), admin);

        assertThat(resultado.getStatus()).isEqualTo(PropostaDeAcao.Status.FALHOU);
        assertThat(resultado.getResultado()).contains("Falhou");
    }
}
