package br.com.intelliform.core.auth.application.port.out;

/** Port de saída para hash de senha. A implementação (BCrypt) fica no adapter. */
public interface CodificadorDeSenha {

    String codificar(String senha);

    boolean confere(String senha, String hash);
}
