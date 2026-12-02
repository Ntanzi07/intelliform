package br.com.intelliform.agent.adapter.ia;

import br.com.intelliform.agent.application.service.ContextoDaConversa;
import br.com.intelliform.agent.application.service.ExecutorDeFerramentas;
import br.com.intelliform.agent.domain.PoliticaDeFerramentas;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Ferramentas que o LLM pode chamar (Spring AI @Tool). São só a "porta de entrada" vinda da IA:
 * cada uma pega o usuário do ToolContext e delega ao {@link ExecutorDeFerramentas}, onde ficam
 * a autorização, a auditoria e o mascaramento (RNF03).
 *
 * <p>Os nomes dos métodos são os nomes das ferramentas usados em
 * {@link br.com.intelliform.agent.domain.PoliticaDeFerramentas}.
 */
@Component
public class FerramentasDoAgente {

    public static final String CHAVE_CONTEXTO = "contexto";

    private final ExecutorDeFerramentas executor;

    public FerramentasDoAgente(ExecutorDeFerramentas executor) {
        this.executor = executor;
    }

    @Tool(name = PoliticaDeFerramentas.LISTAR_CURSOS,
            description = "Lista os cursos OFERECIDOS pela empresa (catálogo), opcionalmente de uma área "
            + "(Programação, Dados, Liderança ou Compliance). NÃO informa nada sobre pessoas nem sobre cursos "
            + "que alguém fez.")
    public String listarCursos(@ToolParam(description = "Área dos cursos; vazio para todas", required = false) String area,
                               ToolContext toolContext) {
        return executor.listarCursos(ctx(toolContext), area);
    }

    @Tool(description = "Consulta o cadastro de um colaborador pelo nome: cargo, departamento, experiência "
            + "e último nível de competência avaliado.")
    public String consultarColaborador(@ToolParam(description = "Nome do colaborador") String nome,
                                       ToolContext toolContext) {
        return executor.consultarColaborador(ctx(toolContext), nome);
    }

    @Tool(description = "Recomenda cursos para um colaborador, usando os documentos institucionais (RAG).")
    public String recomendarCursos(@ToolParam(description = "Nome do colaborador") String nome,
                                   ToolContext toolContext) {
        return executor.recomendarCursos(ctx(toolContext), nome);
    }

    @Tool(description = "Lista os acompanhamentos (reuniões de orientação) já agendados.")
    public String listarAcompanhamentos(@ToolParam(description = "Nome do colaborador; vazio para todos",
            required = false) String nome, ToolContext toolContext) {
        return executor.listarAcompanhamentos(ctx(toolContext), nome);
    }

    @Tool(description = "Propõe agendar uma reunião de acompanhamento com um colaborador. NÃO agenda: cria uma "
            + "proposta que o usuário precisa aprovar.")
    public String proporAcompanhamento(@ToolParam(description = "Nome do colaborador") String nome,
                                       @ToolParam(description = "Data no formato AAAA-MM-DD") String data,
                                       @ToolParam(description = "Objetivo da reunião") String objetivo,
                                       ToolContext toolContext) {
        return executor.proporAcompanhamento(ctx(toolContext), nome, data, objetivo);
    }

    @Tool(description = "Mostra o andamento das solicitações de treinamento do modelo de competência.")
    public String consultarTreinamentosDeModelo(ToolContext toolContext) {
        return executor.consultarTreinamentos(ctx(toolContext));
    }

    @Tool(description = "Propõe retreinar o modelo de classificação de competência. NÃO executa: cria uma "
            + "proposta que o usuário precisa aprovar.")
    public String proporRetreinoDoModelo(@ToolParam(description = "Motivo do retreino") String descricao,
                                         @ToolParam(description = "Quantidade de amostras, entre 500 e 50000",
                                                 required = false) Integer quantidadeAmostras,
                                         ToolContext toolContext) {
        return executor.proporRetreino(ctx(toolContext), descricao, quantidadeAmostras);
    }

    private static ContextoDaConversa ctx(ToolContext toolContext) {
        return (ContextoDaConversa) toolContext.getContext().get(CHAVE_CONTEXTO);
    }
}
