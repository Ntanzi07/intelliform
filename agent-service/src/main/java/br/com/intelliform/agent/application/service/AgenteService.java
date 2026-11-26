package br.com.intelliform.agent.application.service;

import br.com.intelliform.agent.application.port.out.ModeloDeLinguagem;
import br.com.intelliform.agent.application.port.out.ModeloDeLinguagem.Mensagem;
import br.com.intelliform.agent.domain.PoliticaDeFerramentas;
import br.com.intelliform.agent.domain.RegraDeNegocioException;
import br.com.intelliform.agent.domain.UsuarioAutenticado;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * RF04 — Agente de orientação e acompanhamento.
 *
 * <p>Coordena: entende o pedido (LLM), escolhe as ferramentas (consultar colaborador, recomendar
 * cursos via RAG, ver treinamentos...), e para tudo que altera dados cria uma PROPOSTA que o
 * usuário aprova na tela. O agente sugere; o usuário autoriza.
 */
@Service
public class AgenteService {

    static final int MAX_HISTORICO = 8;
    static final int MAX_MENSAGEM = 1000;

    private final ModeloDeLinguagem modelo;
    private final Clock relogio;

    public AgenteService(ModeloDeLinguagem modelo, Clock relogio) {
        this.modelo = modelo;
        this.relogio = relogio;
    }

    public RespostaDoAgente conversar(UsuarioAutenticado usuario, List<Mensagem> historico, String mensagem) {
        if (mensagem == null || mensagem.isBlank()) {
            throw new RegraDeNegocioException("Escreva uma mensagem para o agente");
        }
        if (mensagem.length() > MAX_MENSAGEM) {
            throw new RegraDeNegocioException("Mensagem muito longa (máximo " + MAX_MENSAGEM + " caracteres)");
        }
        Set<String> ferramentas = PoliticaDeFerramentas.permitidasPara(usuario.papel());
        List<Mensagem> recentes = historico.size() > MAX_HISTORICO
                ? historico.subList(historico.size() - MAX_HISTORICO, historico.size()) : historico;

        var contexto = new ContextoDaConversa(usuario);
        String resposta = modelo.responder(instrucoes(usuario, ferramentas), recentes, mensagem, ferramentas, contexto);
        return new RespostaDoAgente(resposta, contexto.ferramentasUsadas(), contexto.propostas(), ferramentas);
    }

    String instrucoes(UsuarioAutenticado usuario, Set<String> ferramentas) {
        return """
                Você é o Orientador IntelliForm, agente de orientação e acompanhamento de carreira da empresa.
                Hoje é %s. Você está conversando com %s, perfil %s.
                Ferramentas liberadas para este perfil: %s. Qualquer pedido que dependa de outra ferramenta
                (por exemplo, dados de colaboradores) NÃO é permitido para este perfil.

                Regras:
                1. Use as ferramentas para obter dados. Nunca invente colaboradores, cursos, níveis ou datas,
                   e nunca diga que um dado pertence a uma pessoa se a ferramenta não disse isso.
                2. Para falar de um colaborador, passe o NOME dele às ferramentas, como o usuário escreveu.
                3. Você não executa ações. Agendar acompanhamento ou pedir retreino só CRIA UMA PROPOSTA,
                   que o usuário precisa aprovar na tela. Diga isso claramente na resposta.
                4. Se uma ferramenta responder ACESSO NEGADO, ou se nenhuma das suas ferramentas atende o pedido
                   (por exemplo, dados de outro colaborador), diga que o perfil do usuário não tem acesso a isso.
                   Não peça mais informações nem tente adivinhar.
                5. Datas no formato AAAA-MM-DD. Converta "amanhã", "próxima segunda" etc. a partir de hoje.
                6. Responda em português do Brasil, em poucas frases.
                """.formatted(LocalDate.now(relogio), usuario.nome(), usuario.papel(),
                String.join(", ", new java.util.TreeSet<>(ferramentas)));
    }

    public record RespostaDoAgente(String texto, List<ContextoDaConversa.FerramentaUsada> ferramentasUsadas,
                                   List<br.com.intelliform.agent.domain.PropostaDeAcao> propostas,
                                   Set<String> ferramentasDisponiveis) {
    }
}
