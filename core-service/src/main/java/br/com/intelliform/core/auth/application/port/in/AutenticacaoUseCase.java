package br.com.intelliform.core.auth.application.port.in;

import br.com.intelliform.core.auth.domain.Sessao;
import br.com.intelliform.core.auth.domain.Usuario;

/** Port de entrada: cadastro de conta e login. */
public interface AutenticacaoUseCase {

    /** Cria uma conta com papel COLABORADOR. */
    Usuario registrar(String nome, String email, String senha);

    Sessao entrar(String email, String senha);
}
