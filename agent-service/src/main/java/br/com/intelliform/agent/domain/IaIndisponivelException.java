package br.com.intelliform.agent.domain;

/** O modelo de linguagem não respondeu (vira HTTP 503). */
public class IaIndisponivelException extends RuntimeException {
    public IaIndisponivelException(String mensagem) {
        super(mensagem);
    }

    public IaIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
