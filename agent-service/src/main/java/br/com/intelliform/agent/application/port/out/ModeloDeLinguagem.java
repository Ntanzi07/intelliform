package br.com.intelliform.agent.application.port.out;

import br.com.intelliform.agent.application.service.ContextoDaConversa;
import br.com.intelliform.agent.domain.IaIndisponivelException;

import java.util.List;
import java.util.Set;

/**
 * Port de saída para o LLM com chamada de ferramentas. Hoje: Spring AI + Ollama (qwen2.5:3b).
 * Trocar de modelo ou de provedor muda só o adapter.
 */
public interface ModeloDeLinguagem {

    /**
     * @param ferramentas nomes das ferramentas que o modelo pode chamar (já filtradas pelo papel)
     * @throws IaIndisponivelException se o modelo não responder
     */
    String responder(String instrucoes, List<Mensagem> historico, String pergunta, Set<String> ferramentas,
                     ContextoDaConversa contexto);

    record Mensagem(boolean doUsuario, String texto) {
    }
}
