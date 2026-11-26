package br.com.intelliform.core.auth.application.port.out;

import br.com.intelliform.core.auth.domain.Sessao;
import br.com.intelliform.core.auth.domain.Usuario;

/** Port de saída para emitir o token de acesso. A implementação (JWT) fica no adapter. */
public interface EmissorDeToken {

    Sessao emitir(Usuario usuario);
}
