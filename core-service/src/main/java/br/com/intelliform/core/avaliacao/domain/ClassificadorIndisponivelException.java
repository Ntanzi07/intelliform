package br.com.intelliform.core.avaliacao.domain;

/** O serviço de ML não respondeu a tempo ou está fora do ar (vira HTTP 503). */
public class ClassificadorIndisponivelException extends RuntimeException {
    public ClassificadorIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
