package br.com.intelliform.core.auth.domain;

/** E-mail ou senha incorretos (vira HTTP 401). A mensagem não diz qual dos dois errou. */
public class CredenciaisInvalidasException extends RuntimeException {
    public CredenciaisInvalidasException() {
        super("E-mail ou senha inválidos");
    }
}
