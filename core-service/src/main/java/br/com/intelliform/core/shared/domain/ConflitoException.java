package br.com.intelliform.core.shared.domain;

/** O dado já existe, por exemplo e-mail duplicado (vira HTTP 409). */
public class ConflitoException extends RuntimeException {
    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
