package br.com.intelliform.agent.application.service;

import br.com.intelliform.agent.application.port.out.ModeloDeLinguagem;
import br.com.intelliform.agent.domain.PoliticaDeFerramentas;
import br.com.intelliform.agent.domain.RegraDeNegocioException;
import br.com.intelliform.agent.domain.UsuarioAutenticado;
import br.com.intelliform.agent.domain.UsuarioAutenticado.Papel;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgenteServiceTest {

    /** LLM falso: guarda o que recebeu e responde algo fixo. */
    static class ModeloFalso implements ModeloDeLinguagem {
        final AtomicReference<Set<String>> ferramentas = new AtomicReference<>();
        final AtomicReference<String> instrucoes = new AtomicReference<>();
        int historicoRecebido;

        @Override
        public String responder(String instrucoes, List<Mensagem> historico, String pergunta, Set<String> permitidas,
                                ContextoDaConversa contexto) {
            this.instrucoes.set(instrucoes);
            this.ferramentas.set(permitidas);
            this.historicoRecebido = historico.size();
            return "ok";
        }
    }

    private final ModeloFalso modelo = new ModeloFalso();
    private final AgenteService agente = new AgenteService(modelo,
            Clock.fixed(Instant.parse("2026-11-26T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void oModeloSoRecebeAsFerramentasDoPapelDoUsuario() {
        var colaborador = new UsuarioAutenticado("u1", "Ana", "a@x.com", Papel.COLABORADOR);

        var resposta = agente.conversar(colaborador, List.of(), "Quais cursos de dados existem?");

        assertThat(modelo.ferramentas.get()).containsExactly(PoliticaDeFerramentas.LISTAR_CURSOS);
        assertThat(resposta.ferramentasDisponiveis()).containsExactly(PoliticaDeFerramentas.LISTAR_CURSOS);
    }

    @Test
    void instrucoesTrazemDataDeHojeERegraDeAprovacao() {
        agente.conversar(new UsuarioAutenticado("u1", "Nathan", "n@x.com", Papel.ADMIN), List.of(), "oi");

        assertThat(modelo.instrucoes.get()).contains("2026-11-26", "Nathan", "CRIA UMA PROPOSTA");
    }

    @Test
    void instrucoesDizemQuaisFerramentasOPerfilTem() {
        agente.conversar(new UsuarioAutenticado("u1", "Ana", "a@x.com", Papel.COLABORADOR), List.of(), "oi");

        assertThat(modelo.instrucoes.get()).contains("Ferramentas liberadas para este perfil: listarCatalogoDeCursos.");
    }

    @Test
    void historicoLongoEhCortadoNasUltimasMensagens() {
        var historico = java.util.stream.IntStream.range(0, 15)
                .mapToObj(i -> new ModeloDeLinguagem.Mensagem(i % 2 == 0, "msg " + i)).toList();

        agente.conversar(new UsuarioAutenticado("u1", "Nathan", "n@x.com", Papel.ADMIN), historico, "oi");

        assertThat(modelo.historicoRecebido).isEqualTo(AgenteService.MAX_HISTORICO);
    }

    @Test
    void mensagemVaziaEhRecusada() {
        var usuario = new UsuarioAutenticado("u1", "Nathan", "n@x.com", Papel.ADMIN);
        assertThatThrownBy(() -> agente.conversar(usuario, List.of(), "  ")).isInstanceOf(RegraDeNegocioException.class);
    }
}
