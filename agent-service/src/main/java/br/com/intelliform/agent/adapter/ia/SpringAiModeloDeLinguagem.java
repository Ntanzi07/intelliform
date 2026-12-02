package br.com.intelliform.agent.adapter.ia;

import br.com.intelliform.agent.application.port.out.ModeloDeLinguagem;
import br.com.intelliform.agent.application.service.ContextoDaConversa;
import br.com.intelliform.agent.domain.IaIndisponivelException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Adapter de saída: Spring AI + Ollama. O Spring AI cuida do ciclo "o modelo pede uma ferramenta →
 * executa → devolve o resultado ao modelo" até a resposta final.
 *
 * <p>RNF03: o modelo recebe SOMENTE as ferramentas permitidas para o papel do usuário.
 */
@Component
class SpringAiModeloDeLinguagem implements ModeloDeLinguagem {

    private static final Logger log = LoggerFactory.getLogger(SpringAiModeloDeLinguagem.class);

    private final ChatClient chatClient;
    private final List<ToolCallback> todasAsFerramentas;

    SpringAiModeloDeLinguagem(ChatClient.Builder builder, FerramentasDoAgente ferramentas) {
        this.chatClient = builder.build();
        this.todasAsFerramentas = Arrays.asList(ToolCallbacks.from(ferramentas));
    }

    @Override
    public String responder(String instrucoes, List<Mensagem> historico, String pergunta, Set<String> permitidas,
                            ContextoDaConversa contexto) {
        List<ToolCallback> ferramentas = todasAsFerramentas.stream()
                .filter(f -> permitidas.contains(f.getToolDefinition().name()))
                .toList();
        List<Message> mensagens = historico.stream()
                .<Message>map(m -> m.doUsuario() ? new UserMessage(m.texto()) : new AssistantMessage(m.texto()))
                .toList();
        try {
            return chatClient.prompt()
                    .system(instrucoes)
                    .messages(mensagens)
                    .user(pergunta)
                    .toolCallbacks(ferramentas)
                    .toolContext(Map.of(FerramentasDoAgente.CHAVE_CONTEXTO, contexto))
                    .call()
                    .content();
        } catch (RuntimeException e) {
            log.warn("Falha ao consultar o modelo de linguagem: {}", e.getMessage());
            throw new IaIndisponivelException("O agente está indisponível no momento. Tente de novo em instantes.", e);
        }
    }
}
