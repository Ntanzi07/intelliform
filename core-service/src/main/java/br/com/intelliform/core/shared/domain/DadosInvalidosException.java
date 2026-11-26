package br.com.intelliform.core.shared.domain;

/** Regra de negócio violada pelos dados recebidos (vira HTTP 400). */
public class DadosInvalidosException extends RuntimeException {
    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
