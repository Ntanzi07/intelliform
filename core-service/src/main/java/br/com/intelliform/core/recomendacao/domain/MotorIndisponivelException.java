package br.com.intelliform.core.recomendacao.domain;

/** O serviço de IA não respondeu, respondeu com erro ou o circuito está aberto. */
public class MotorIndisponivelException extends RuntimeException {
    public MotorIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
