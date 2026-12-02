package br.com.intelliform.agent.domain;

/** O core-service falhou ao atender o agente (vira HTTP 502). */
public class ServicoExternoException extends RuntimeException {
    public ServicoExternoException(String mensagem) {
        super(mensagem);
    }

    public ServicoExternoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
