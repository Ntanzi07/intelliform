package br.com.intelliform.agent.application.service;

import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.UsuarioAutenticado;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Estado de UMA mensagem ao agente: quem está falando e o que o agente fez com as ferramentas.
 * Viaja até as ferramentas pelo ToolContext do Spring AI; nada disso é enviado ao LLM.
 */
public class ContextoDaConversa {

    private final UsuarioAutenticado usuario;
    private final List<FerramentaUsada> ferramentasUsadas = new CopyOnWriteArrayList<>();
    private final List<PropostaDeAcao> propostas = new CopyOnWriteArrayList<>();

    public ContextoDaConversa(UsuarioAutenticado usuario) {
        this.usuario = usuario;
    }

    public UsuarioAutenticado usuario() {
        return usuario;
    }

    void registrarUso(String ferramenta, String argumentos, boolean permitida) {
        ferramentasUsadas.add(new FerramentaUsada(ferramenta, argumentos, permitida));
    }

    void registrarProposta(PropostaDeAcao proposta) {
        propostas.add(proposta);
    }

    public List<FerramentaUsada> ferramentasUsadas() {
        return Collections.unmodifiableList(ferramentasUsadas);
    }

    public List<PropostaDeAcao> propostas() {
        return Collections.unmodifiableList(propostas);
    }

    public record FerramentaUsada(String nome, String argumentos, boolean permitida) {
    }
}
